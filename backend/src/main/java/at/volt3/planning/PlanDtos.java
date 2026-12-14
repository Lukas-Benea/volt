package at.volt3.planning;

import at.volt3.planning.core.Connector;
import at.volt3.planning.core.PlanOutcome;
import at.volt3.planning.core.RouteProfile.ElevationSample;
import at.volt3.planning.core.Strategy;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class PlanDtos {

    private PlanDtos() {}

    public record PlaceInput(
            @NotBlank @Size(max = 200) String label,
            @DecimalMin("-90") @DecimalMax("90") double lat,
            @DecimalMin("-180") @DecimalMax("180") double lon) {}

    public record Filters(Set<Connector> connectors, @Min(0) @Max(350) Integer minPowerKw) {}

    public record PlanRequest(
            @NotNull @Valid PlaceInput origin,
            @NotNull @Valid PlaceInput destination,
            @Size(max = 5) List<@Valid @NotNull PlaceInput> waypoints,
            UUID vehicleId,
            @Min(0) @Max(100) Integer startSocPct,
            @Min(5) @Max(50) Integer reservePct,
            @Min(50) @Max(100) Integer chargeTargetPct,
            OffsetDateTime departureAt,
            Boolean avoidHighways,
            @Valid Filters filters) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PlanResponse(
            RouteDto route,
            WeatherDto weather,
            VehicleRef vehicle,
            PlanInputs inputs,
            List<StrategyPlan> plans,
            List<Warning> warnings,
            int stationsConsidered,
            Assumptions assumptions) {}

    public record RouteDto(
            String geometry,
            int distanceM,
            int durationS,
            int climbM,
            int descentM,
            List<ElevationSample> elevationProfile) {}

    /** @param source "open-meteo" or "default" when no forecast was available */
    public record WeatherDto(double temperatureC, double consumptionFactor, String source) {}

    public record VehicleRef(UUID id, String label, BigDecimal usableBatteryKwh, int ratedRangeKm) {}

    public record PlanInputs(
            PlaceInput origin,
            PlaceInput destination,
            List<PlaceInput> waypoints,
            int startSocPct,
            int reservePct,
            int chargeTargetPct,
            OffsetDateTime departureAt,
            boolean avoidHighways,
            Set<Connector> connectors,
            int minPowerKw) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StrategyPlan(
            Strategy strategy,
            PlanOutcome.Status status,
            boolean recommended,
            boolean startBelowReserve,
            List<StopDto> stops,
            SummaryDto summary,
            Double strandedAtKm,
            StationRef lastReachable) {}

    public record StopDto(
            int position,
            long stationId,
            String name,
            String operator,
            String address,
            double lat,
            double lon,
            Connector connector,
            double powerKw,
            double routeKm,
            double detourKm,
            int arriveSocPct,
            int departSocPct,
            int chargeSeconds,
            double energyAddedKwh,
            BigDecimal cost,
            String usageCost) {}

    public record SummaryDto(
            double distanceKm,
            int driveSeconds,
            int chargeSeconds,
            int stopOverheadSeconds,
            int totalSeconds,
            OffsetDateTime departureAt,
            OffsetDateTime arrivalAt,
            int arrivalSocPct,
            double energyKwh,
            BigDecimal costOnRoute,
            BigDecimal costTotal,
            BigDecimal costPer100Km,
            String currency,
            double co2SavedKg,
            double co2PetrolKg,
            double co2ElectricKg) {}

    public record StationRef(long stationId, String name, double routeKm) {}

    public record Warning(String code, String message) {}

    /** Shown in the UI so every number can be explained. */
    public record Assumptions(
            double petrolLitresPer100Km,
            double petrolKgCo2PerLitre,
            double gridGCo2PerKwh,
            double chargingEfficiency,
            int stopOverheadMinutes,
            double corridorKm) {}
}
