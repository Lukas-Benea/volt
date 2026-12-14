package at.volt3.user;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {}

    public record UserDto(UUID id, String email, String displayName, Instant createdAt, SettingsDto settings) {

        public static UserDto of(User u, UserSettings s) {
            return new UserDto(u.id, u.email, u.displayName, u.createdAt, SettingsDto.of(s));
        }
    }

    public record SettingsDto(
            @NotNull UserSettings.UnitSystem unitSystem,
            boolean avoidHighways,
            @NotNull UserSettings.Theme theme,
            @Min(5) @Max(50) int defaultReservePct,
            @Min(50) @Max(100) int defaultChargeTargetPct,
            @NotNull @DecimalMin("0") @DecimalMax("5") BigDecimal priceHomeKwh,
            @NotNull @DecimalMin("0") @DecimalMax("5") BigDecimal priceAcKwh,
            @NotNull @DecimalMin("0") @DecimalMax("5") BigDecimal priceDcKwh,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
            @NotBlank @Pattern(regexp = "en|de") String locale) {

        public static SettingsDto of(UserSettings s) {
            return new SettingsDto(s.unitSystem, s.avoidHighways, s.theme, s.defaultReservePct,
                    s.defaultChargeTargetPct, s.priceHomeKwh, s.priceAcKwh, s.priceDcKwh, s.currency, s.locale);
        }
    }

    public record UpdateProfileRequest(
            @Size(min = 2, max = 60) String displayName,
            @Email @Size(max = 254) String email,
            /* Required when the email changes. */
            String currentPassword) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    public record DeleteAccountRequest(@NotBlank String currentPassword) {}
}
