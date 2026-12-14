package at.volt3.trip;

import at.volt3.planning.PlanDtos.PlanRequest;
import at.volt3.planning.core.Connector;
import at.volt3.planning.core.RouteProfile.ElevationSample;
import at.volt3.planning.core.Strategy;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class TripDtos {

    private TripDtos() {}

    /**
     * Saving re-runs the plan on the server (route and stations are cached, so this is cheap)
     * instead of trusting numbers sent by the browser.
     */
    public record SaveTripRequest(
            @NotNull @Valid PlanRequest plan,
            @NotNull Strategy strategy,
            @Size(max = 120) String title) {}

    public record RenameRequest(@NotBlank @Size(max = 120) String title) {}

    public record PlaceDto(String label, double lat, double lon) {}

    public record StopDto(
            int position,
            Long stationId,
            String name,
            String operator,
            double lat,
            double lon,
            Connector connector,
            BigDecimal powerKw,
            BigDecimal routeKm,
            int arriveSocPct,
            int departSocPct,
            int chargeSeconds,
            BigDecimal cost) {}

    public record TripSummaryDto(
            UUID id,
            String title,
            String vehicleLabel,
            PlaceDto origin,
            PlaceDto destination,
            Strategy strategy,
            int distanceM,
            int driveSeconds,
            int chargeSeconds,
            int stopCount,
            BigDecimal cost,
            String currency,
            double co2SavedKg,
            boolean shared,
            OffsetDateTime departureAt,
            Instant createdAt) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TripDto(
            UUID id,
            String title,
            UUID vehicleId,
            String vehicleLabel,
            PlaceDto origin,
            PlaceDto destination,
            List<PlaceDto> waypoints,
            Strategy strategy,
            int startSocPct,
            int reservePct,
            int arrivalSocPct,
            int distanceM,
            int driveSeconds,
            int chargeSeconds,
            BigDecimal energyKwh,
            BigDecimal cost,
            String currency,
            double co2SavedKg,
            BigDecimal temperatureC,
            String geometry,
            List<ElevationSample> elevationProfile,
            List<StopDto> stops,
            String shareUrl,
            OffsetDateTime departureAt,
            Instant createdAt) {}

    public record TripPage(List<TripSummaryDto> items, int page, int size, long total) {}

    public record ShareDto(String token, String url) {}

    public record StatsDto(
            int trips,
            double distanceKm,
            double co2SavedKg,
            double energyKwh,
            int chargingStops,
            List<MonthDto> months) {}

    public record MonthDto(String month, double distanceKm, int trips) {}
}
