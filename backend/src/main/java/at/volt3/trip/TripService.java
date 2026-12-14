package at.volt3.trip;

import at.volt3.common.error.ApiException;
import at.volt3.planning.PlanDtos.PlaceInput;
import at.volt3.planning.PlanDtos.PlanResponse;
import at.volt3.planning.PlanDtos.StrategyPlan;
import at.volt3.planning.PlanService;
import at.volt3.planning.core.PlanOutcome;
import at.volt3.trip.TripDtos.MonthDto;
import at.volt3.trip.TripDtos.PlaceDto;
import at.volt3.trip.TripDtos.SaveTripRequest;
import at.volt3.trip.TripDtos.ShareDto;
import at.volt3.trip.TripDtos.StatsDto;
import at.volt3.trip.TripDtos.StopDto;
import at.volt3.trip.TripDtos.TripDto;
import at.volt3.trip.TripDtos.TripPage;
import at.volt3.trip.TripDtos.TripSummaryDto;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class TripService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Inject
    TripRepository trips;

    @Inject
    PlanService planner;

    @ConfigProperty(name = "volt.public-url")
    String publicUrl;

    /** Plans again on the server and stores the chosen strategy (external calls happen outside the transaction). */
    public TripDto save(UUID userId, SaveTripRequest req) {
        PlanService.Computed computed = planner.compute(userId, req.plan());
        PlanResponse plan = computed.response();
        StrategyPlan chosen = plan.plans().stream()
                .filter(p -> p.strategy() == req.strategy())
                .findFirst()
                .orElseThrow();
        if (chosen.status() == PlanOutcome.Status.UNREACHABLE) {
            throw new ApiException(422, "PLAN_UNREACHABLE",
                    "This plan cannot reach the destination, so it cannot be saved.");
        }
        return QuarkusTransaction.requiringNew().call(() -> toDto(persist(userId, req, plan, chosen, computed)));
    }

    private Trip persist(UUID userId, SaveTripRequest req, PlanResponse plan, StrategyPlan chosen,
                         PlanService.Computed computed) {
        var in = plan.inputs();
        var summary = chosen.summary();
        Trip t = new Trip();
        t.userId = userId;
        t.vehicleId = computed.vehicle().id;
        t.vehicleLabel = computed.vehicle().label();
        t.title = req.title() == null || req.title().isBlank()
                ? shortLabel(in.origin().label()) + " to " + shortLabel(in.destination().label())
                : req.title().trim();
        t.originLabel = in.origin().label();
        t.originLat = in.origin().lat();
        t.originLon = in.origin().lon();
        t.destinationLabel = in.destination().label();
        t.destinationLat = in.destination().lat();
        t.destinationLon = in.destination().lon();
        t.strategy = chosen.strategy();
        t.startSocPct = (short) in.startSocPct();
        t.reservePct = (short) in.reservePct();
        t.arrivalSocPct = (short) summary.arrivalSocPct();
        t.distanceM = (int) Math.round(summary.distanceKm() * 1000);
        t.driveS = summary.driveSeconds();
        t.chargeS = summary.chargeSeconds();
        t.energyKwh = BigDecimal.valueOf(summary.energyKwh());
        t.costEstimate = summary.costTotal();
        t.currency = summary.currency();
        t.co2SavedG = (int) Math.round(summary.co2SavedKg() * 1000);
        t.temperatureC = BigDecimal.valueOf(plan.weather().temperatureC());
        t.geometry = plan.route().geometry();
        t.elevationProfile = plan.route().elevationProfile();
        t.departureAt = summary.departureAt();
        short pos = 0;
        for (PlaceInput w : in.waypoints()) {
            TripWaypoint wp = new TripWaypoint();
            wp.trip = t;
            wp.position = pos++;
            wp.label = w.label();
            wp.lat = w.lat();
            wp.lon = w.lon();
            t.waypoints.add(wp);
        }
        for (var s : chosen.stops()) {
            TripChargingStop stop = new TripChargingStop();
            stop.trip = t;
            stop.position = (short) s.position();
            stop.ocmId = s.stationId();
            stop.name = s.name();
            stop.operator = s.operator();
            stop.lat = s.lat();
            stop.lon = s.lon();
            stop.powerKw = BigDecimal.valueOf(s.powerKw());
            stop.connector = s.connector();
            stop.routeKm = BigDecimal.valueOf(s.routeKm());
            stop.arriveSocPct = (short) s.arriveSocPct();
            stop.departSocPct = (short) s.departSocPct();
            stop.chargeS = s.chargeSeconds();
            stop.costEstimate = s.cost();
            t.stops.add(stop);
        }
        trips.persist(t);
        return t;
    }

    @Transactional
    public TripPage list(UUID userId, int page, int size) {
        List<TripSummaryDto> items = trips.page(userId, page, size).stream().map(TripService::summary).toList();
        return new TripPage(items, page, size, trips.countFor(userId));
    }

    @Transactional
    public TripDto get(UUID userId, UUID id) {
        return toDto(owned(userId, id));
    }

    @Transactional
    public TripDto rename(UUID userId, UUID id, String title) {
        Trip t = owned(userId, id);
        t.title = title.trim();
        return toDto(t);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        trips.delete(owned(userId, id));
    }

    @Transactional
    public ShareDto share(UUID userId, UUID id) {
        Trip t = owned(userId, id);
        if (t.shareToken == null) {
            byte[] bytes = new byte[16];
            RANDOM.nextBytes(bytes);
            t.shareToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }
        return new ShareDto(t.shareToken, shareUrl(t.shareToken));
    }

    @Transactional
    public void unshare(UUID userId, UUID id) {
        owned(userId, id).shareToken = null;
    }

    /** Public view: the same snapshot without owner-specific fields. */
    @Transactional
    public TripDto shared(String token) {
        Trip t = trips.findByShareToken(token)
                .orElseThrow(() -> new ApiException(404, "SHARE_NOT_FOUND",
                        "This link does not exist or was turned off by its owner."));
        TripDto full = toDto(t);
        return new TripDto(null, full.title(), null, full.vehicleLabel(), full.origin(), full.destination(),
                full.waypoints(), full.strategy(), full.startSocPct(), full.reservePct(), full.arrivalSocPct(),
                full.distanceM(), full.driveSeconds(), full.chargeSeconds(), full.energyKwh(), full.cost(),
                full.currency(), full.co2SavedKg(), full.temperatureC(), full.geometry(), full.elevationProfile(),
                full.stops(), null, full.departureAt(), full.createdAt());
    }

    @Transactional
    public Gpx gpx(UUID userId, UUID id) {
        Trip t = owned(userId, id);
        return new Gpx(slug(t.title) + ".gpx", GpxWriter.write(t));
    }

    public record Gpx(String fileName, String content) {}

    @Transactional
    public StatsDto stats(UUID userId) {
        Object[] totals = trips.totals(userId);
        List<MonthDto> months = trips.monthly(userId).stream()
                .map(r -> new MonthDto((String) r[0], round1(((Number) r[1]).doubleValue() / 1000),
                        ((Number) r[2]).intValue()))
                .toList();
        return new StatsDto(
                ((Number) totals[2]).intValue(),
                round1(((Number) totals[0]).doubleValue() / 1000),
                round1(((Number) totals[1]).doubleValue() / 1000),
                round1(((Number) totals[3]).doubleValue()),
                ((Number) totals[4]).intValue(),
                months);
    }

    private Trip owned(UUID userId, UUID id) {
        return trips.findOwned(id, userId).orElseThrow(() -> ApiException.notFound("Trip"));
    }

    private TripDto toDto(Trip t) {
        return new TripDto(t.id, t.title, t.vehicleId, t.vehicleLabel,
                new PlaceDto(t.originLabel, t.originLat, t.originLon),
                new PlaceDto(t.destinationLabel, t.destinationLat, t.destinationLon),
                t.waypoints.stream().map(w -> new PlaceDto(w.label, w.lat, w.lon)).toList(),
                t.strategy, t.startSocPct, t.reservePct, t.arrivalSocPct, t.distanceM, t.driveS, t.chargeS,
                t.energyKwh, t.costEstimate, t.currency, t.co2SavedG / 1000.0, t.temperatureC, t.geometry,
                t.elevationProfile,
                t.stops.stream().map(s -> new StopDto(s.position, s.ocmId, s.name, s.operator, s.lat, s.lon,
                        s.connector, s.powerKw, s.routeKm, s.arriveSocPct, s.departSocPct, s.chargeS,
                        s.costEstimate)).toList(),
                t.shareToken == null ? null : shareUrl(t.shareToken),
                t.departureAt, t.createdAt);
    }

    private static TripSummaryDto summary(Trip t) {
        return new TripSummaryDto(t.id, t.title, t.vehicleLabel,
                new PlaceDto(t.originLabel, t.originLat, t.originLon),
                new PlaceDto(t.destinationLabel, t.destinationLat, t.destinationLon),
                t.strategy, t.distanceM, t.driveS, t.chargeS, t.stops.size(), t.costEstimate, t.currency,
                t.co2SavedG / 1000.0, t.shareToken != null, t.departureAt, t.createdAt);
    }

    private String shareUrl(String token) {
        return publicUrl.replaceAll("/$", "") + "/s/" + token;
    }

    private static String shortLabel(String label) {
        int comma = label.indexOf(',');
        return comma > 0 ? label.substring(0, comma) : label;
    }

    static String slug(String title) {
        String s = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s.isEmpty() ? "volt3-trip" : s;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
