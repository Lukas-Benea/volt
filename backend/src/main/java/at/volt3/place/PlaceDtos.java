package at.volt3.place;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class PlaceDtos {

    private PlaceDtos() {}

    public record PlaceRequest(
            @NotNull SavedPlace.Kind kind,
            @NotBlank @Size(max = 60) String label,
            @NotBlank @Size(max = 200) String address,
            @DecimalMin("-90") @DecimalMax("90") double lat,
            @DecimalMin("-180") @DecimalMax("180") double lon) {}

    public record PlaceDto(UUID id, SavedPlace.Kind kind, String label, String address, double lat, double lon) {
        public static PlaceDto of(SavedPlace p) {
            return new PlaceDto(p.id, p.kind, p.label, p.address, p.lat, p.lon);
        }
    }

    public record RecentSearchRequest(
            @NotBlank @Size(max = 200) String label,
            @DecimalMin("-90") @DecimalMax("90") double lat,
            @DecimalMin("-180") @DecimalMax("180") double lon) {}

    public record RecentSearchDto(UUID id, String label, double lat, double lon, Instant searchedAt) {
        public static RecentSearchDto of(RecentSearch r) {
            return new RecentSearchDto(r.id, r.label, r.lat, r.lon, r.searchedAt);
        }
    }
}
