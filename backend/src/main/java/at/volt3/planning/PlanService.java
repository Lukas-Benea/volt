package at.volt3.planning;

import at.volt3.common.error.ApiException;
import at.volt3.integration.GeoPoint;
import at.volt3.integration.ocm.StationGateway;
import at.volt3.integration.openmeteo.WeatherGateway;
import at.volt3.integration.ors.RoutingGateway;
import at.volt3.planning.PlanDtos.Assumptions;
import at.volt3.planning.PlanDtos.PlaceInput;
import at.volt3.planning.PlanDtos.PlanInputs;
import at.volt3.planning.PlanDtos.PlanRequest;
import at.volt3.planning.PlanDtos.PlanResponse;
import at.volt3.planning.PlanDtos.RouteDto;
import at.volt3.planning.PlanDtos.StationRef;
import at.volt3.planning.PlanDtos.StopDto;
import at.volt3.planning.PlanDtos.StrategyPlan;
import at.volt3.planning.PlanDtos.SummaryDto;
import at.volt3.planning.PlanDtos.VehicleRef;
import at.volt3.planning.PlanDtos.Warning;
import at.volt3.planning.PlanDtos.WeatherDto;
import at.volt3.planning.core.CandidateStation;
import at.volt3.planning.core.ChargingPlanner;
import at.volt3.planning.core.Connector;
import at.volt3.planning.core.EnergyModel;
import at.volt3.planning.core.GeoMath;
import at.volt3.planning.core.PlanOutcome;
import at.volt3.planning.core.PlanParameters;
import at.volt3.planning.core.PlannedStop;
import at.volt3.planning.core.Polyline;
import at.volt3.planning.core.RoutePoint;
import at.volt3.planning.core.RouteProfile;
import at.volt3.planning.core.Station;
import at.volt3.planning.core.StationSelector;
import at.volt3.planning.core.Strategy;
import at.volt3.planning.core.VehicleSpec;
import at.volt3.user.UserSettings;
import at.volt3.user.UserSettingsRepository;
import at.volt3.vehicle.Vehicle;
import at.volt3.vehicle.VehicleService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Turns a plan request into a route, weather, stations and one plan per strategy. */
@ApplicationScoped
public class PlanService {

    static final double DEFAULT_TEMPERATURE_C = 15;
    static final double DETOUR_SPEED_KMH = 50;
    static final int ELEVATION_SAMPLES = 240;

    @Inject
    VehicleService vehicles;

    @Inject
    UserSettingsRepository settingsRepository;

    @Inject
    RoutingGateway routing;

    @Inject
    StationGateway stations;

    @Inject
    WeatherGateway weather;

    @Inject
    PlanningConfig.Planning planningConfig;

    @Inject
    PlanningConfig.Co2 co2Config;

    /** Everything the trip module needs to store a plan. */
    public record Computed(PlanResponse response, Vehicle vehicle, UserSettings settings) {}

    public PlanResponse plan(UUID userId, PlanRequest req) {
        return compute(userId, req).response();
    }

    /** Not transactional on purpose: external calls should not hold a database connection. */
    public Computed compute(UUID userId, PlanRequest req) {
        Vehicle vehicle = vehicles.activeOrThrow(userId, req.vehicleId());
        UserSettings settings = QuarkusTransaction.requiringNew().call(() -> settingsRepository.forUser(userId));

        List<PlaceInput> waypoints = req.waypoints() == null ? List.of() : req.waypoints();
        if (GeoMath.haversineKm(req.origin().lat(), req.origin().lon(),
                req.destination().lat(), req.destination().lon()) < 0.2 && waypoints.isEmpty()) {
            throw ApiException.field(422, "SAME_PLACE", "destination", "Start and destination are the same place.");
        }

        int startSoc = req.startSocPct() != null ? req.startSocPct() : vehicle.lastSocPct;
        int reserve = req.reservePct() != null ? req.reservePct() : settings.defaultReservePct;
        int target = req.chargeTargetPct() != null ? req.chargeTargetPct() : settings.defaultChargeTargetPct;
        if (target <= reserve + 10) {
            throw ApiException.field(400, "TARGET_TOO_LOW", "chargeTargetPct",
                    "The charge target has to be at least 10 % above the reserve.");
        }
        boolean avoidHighways = req.avoidHighways() != null ? req.avoidHighways() : settings.avoidHighways;
        OffsetDateTime departure = req.departureAt() != null ? req.departureAt() : OffsetDateTime.now(ZoneOffset.UTC);
        Set<Connector> allowed = EnumSet.noneOf(Connector.class);
        if (req.filters() != null && req.filters().connectors() != null) {
            allowed.addAll(req.filters().connectors());
        }
        int minPower = req.filters() == null || req.filters().minPowerKw() == null ? 0 : req.filters().minPowerKw();

        List<Warning> warnings = new ArrayList<>();
        VehicleSpec spec = specOf(vehicle);

        List<GeoPoint> stops = new ArrayList<>();
        stops.add(new GeoPoint(req.origin().lat(), req.origin().lon()));
        waypoints.forEach(w -> stops.add(new GeoPoint(w.lat(), w.lon())));
        stops.add(new GeoPoint(req.destination().lat(), req.destination().lon()));
        RoutingGateway.RouteResult route = routing.route(List.copyOf(stops), avoidHighways);

        WeatherDto weatherDto = temperature(route, departure, warnings);
        RouteProfile profile = new RouteProfile(route.points(), route.durationS(), spec, weatherDto.temperatureC());

        List<Station> raw;
        try {
            raw = stations.alongRoute(route.points(), planningConfig.corridorKm());
        } catch (ApiException e) {
            raw = List.of();
            warnings.add(new Warning("STATIONS_UNAVAILABLE",
                    "Charging stations could not be loaded. The route is shown without stops."));
        }
        List<CandidateStation> candidates = StationSelector.select(
                profile, raw, spec, allowed, minPower, planningConfig.corridorKm());
        if (!raw.isEmpty() && candidates.isEmpty()) {
            warnings.add(new Warning("FILTERS_TOO_STRICT",
                    "No station on this route matches your car and filters."));
        }

        PlanParameters params = new PlanParameters(startSoc, reserve, target,
                planningConfig.stopOverheadMinutes() * 60.0, DETOUR_SPEED_KMH);
        List<PlanOutcome> outcomes = Arrays.stream(Strategy.values())
                .map(s -> ChargingPlanner.plan(profile, spec, candidates, params, s))
                .toList();
        PlanOutcome fastest = outcomes.stream()
                .filter(o -> o.status() != PlanOutcome.Status.UNREACHABLE)
                .min(Comparator.comparingDouble(PlanOutcome::totalSeconds)
                        .thenComparingInt(o -> o.stops().size()))
                .orElse(null);
        if (startSoc < reserve) {
            warnings.add(new Warning("START_BELOW_RESERVE",
                    "You start below your reserve. The first leg may use part of it."));
        }

        List<StrategyPlan> plans = outcomes.stream()
                .map(o -> toDto(o, o == fastest, profile, spec, settings, departure))
                .toList();

        RouteDto routeDto = new RouteDto(
                Polyline.encode(route.points()),
                (int) Math.round(route.distanceM()),
                (int) Math.round(route.durationS()),
                (int) Math.round(profile.climbM()),
                (int) Math.round(profile.descentM()),
                profile.elevationProfile(ELEVATION_SAMPLES));

        PlanResponse response = new PlanResponse(
                routeDto,
                weatherDto,
                new VehicleRef(vehicle.id, vehicle.label(), vehicle.usableBatteryKwh, vehicle.ratedRangeKm()),
                new PlanInputs(req.origin(), req.destination(), waypoints, startSoc, reserve, target, departure,
                        avoidHighways, allowed, minPower),
                plans,
                warnings,
                candidates.size(),
                new Assumptions(co2Config.petrolLitresPer100km(), co2Config.petrolKgPerLitre(),
                        co2Config.gridGPerKwh(), TripMath.CHARGING_EFFICIENCY,
                        planningConfig.stopOverheadMinutes(), planningConfig.corridorKm()));
        return new Computed(response, vehicle, settings);
    }

    private WeatherDto temperature(RoutingGateway.RouteResult route, OffsetDateTime departure, List<Warning> warnings) {
        RoutePoint start = route.points().getFirst();
        RoutePoint middle = route.points().get(route.points().size() / 2);
        OptionalDouble atStart = weather.temperatureAt(start.lat(), start.lon(), departure.toInstant());
        OptionalDouble atMiddle = weather.temperatureAt(middle.lat(), middle.lon(),
                departure.toInstant().plusSeconds((long) (route.durationS() / 2)));
        double sum = 0;
        int n = 0;
        for (OptionalDouble t : List.of(atStart, atMiddle)) {
            if (t.isPresent()) {
                sum += t.getAsDouble();
                n++;
            }
        }
        if (n == 0) {
            warnings.add(new Warning("WEATHER_UNAVAILABLE",
                    "No forecast for this departure. Planned for mild weather."));
            return new WeatherDto(DEFAULT_TEMPERATURE_C, 1.0, "default");
        }
        double t = TripMath.round1(sum / n);
        return new WeatherDto(t, TripMath.round2(EnergyModel.temperatureFactor(t)), "open-meteo");
    }

    private StrategyPlan toDto(PlanOutcome o, boolean recommended, RouteProfile profile, VehicleSpec spec,
                               UserSettings settings, OffsetDateTime departure) {
        if (o.status() == PlanOutcome.Status.UNREACHABLE) {
            StationRef last = o.lastReachable() == null ? null : new StationRef(
                    o.lastReachable().station().id(), o.lastReachable().station().name(),
                    TripMath.round1(o.lastReachable().routeKm()));
            return new StrategyPlan(o.strategy(), o.status(), false, o.startBelowReserve(), List.of(), null,
                    o.strandedAtKm(), last);
        }
        List<StopDto> stops = new ArrayList<>();
        BigDecimal onRoute = BigDecimal.ZERO;
        double addedKwh = 0;
        double detourKm = 0;
        int position = 1;
        for (PlannedStop s : o.stops()) {
            CandidateStation c = s.candidate();
            BigDecimal price = c.dc() ? settings.priceDcKwh : settings.priceAcKwh;
            BigDecimal cost = TripMath.chargeCost(s.energyAddedKwh(), price);
            onRoute = onRoute.add(cost);
            addedKwh += s.energyAddedKwh();
            detourKm += 2 * c.detourKm();
            stops.add(new StopDto(position++, c.station().id(), c.station().name(), c.station().operator(),
                    c.station().address(), c.station().lat(), c.station().lon(), c.connector(), c.powerKw(),
                    TripMath.round1(c.routeKm()), TripMath.round1(c.detourKm()), s.arriveSocPct(), s.departSocPct(),
                    (int) Math.round(s.chargeSeconds()), TripMath.round1(s.energyAddedKwh()), cost,
                    c.station().usageCost()));
        }
        double distanceKm = profile.lengthKm() + detourKm;
        double fromStartKwh = Math.max(0, o.energyKwh() - addedKwh);
        BigDecimal total = onRoute.add(TripMath.chargeCost(fromStartKwh, settings.priceHomeKwh));
        BigDecimal per100 = distanceKm <= 0 ? BigDecimal.ZERO
                : total.multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(distanceKm), 2, RoundingMode.HALF_UP);
        double petrol = TripMath.petrolKg(distanceKm, co2Config.petrolLitresPer100km(), co2Config.petrolKgPerLitre());
        double electric = TripMath.electricKg(o.energyKwh(), co2Config.gridGPerKwh());
        int totalSeconds = (int) Math.round(o.totalSeconds());

        SummaryDto summary = new SummaryDto(
                TripMath.round1(distanceKm),
                (int) Math.round(o.driveSeconds()),
                (int) Math.round(o.chargeSeconds()),
                (int) Math.round(o.overheadSeconds()),
                totalSeconds,
                departure,
                departure.plusSeconds(totalSeconds),
                o.arrivalSocPct(),
                TripMath.round1(o.energyKwh()),
                onRoute,
                total,
                per100,
                settings.currency,
                TripMath.round1(petrol - electric),
                TripMath.round1(petrol),
                TripMath.round1(electric));
        return new StrategyPlan(o.strategy(), o.status(), recommended, o.startBelowReserve(), stops, summary,
                null, null);
    }

    static VehicleSpec specOf(Vehicle v) {
        Set<Connector> connectors = Arrays.stream(v.connectors).map(Connector::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Connector.class)));
        return new VehicleSpec(v.usableBatteryKwh.doubleValue(), v.consumptionKwh100km.doubleValue(),
                v.maxDcKw.doubleValue(), v.maxAcKw.doubleValue(), v.massKg, connectors);
    }
}
