package at.volt3.user;

import at.volt3.auth.PasswordHasher;
import at.volt3.common.error.ApiException;
import at.volt3.user.UserDtos.ChangePasswordRequest;
import at.volt3.user.UserDtos.SettingsDto;
import at.volt3.user.UserDtos.UpdateProfileRequest;
import at.volt3.user.UserDtos.UserDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.UUID;

@ApplicationScoped
public class UserService {

    @Inject
    UserRepository users;

    @Inject
    UserSettingsRepository settings;

    @Inject
    PasswordHasher hasher;

    @Transactional
    public UserDto me(UUID userId) {
        return UserDto.of(load(userId), settings.forUser(userId));
    }

    @Transactional
    public UserDto updateProfile(UUID userId, UpdateProfileRequest req) {
        User user = load(userId);
        if (req.displayName() != null && !req.displayName().isBlank()) {
            user.displayName = req.displayName().trim();
        }
        if (req.email() != null && !req.email().equalsIgnoreCase(user.email)) {
            String email = req.email().trim().toLowerCase();
            requirePassword(user, req.currentPassword());
            if (users.emailTaken(email, userId)) {
                throw ApiException.field(409, "EMAIL_TAKEN", "email", "This email is already registered.");
            }
            user.email = email;
        }
        return UserDto.of(user, settings.forUser(userId));
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest req) {
        User user = load(userId);
        requirePassword(user, req.currentPassword());
        user.passwordHash = hasher.hash(req.newPassword());
    }

    @Transactional
    public SettingsDto settings(UUID userId) {
        return SettingsDto.of(settings.forUser(userId));
    }

    @Transactional
    public SettingsDto updateSettings(UUID userId, SettingsDto dto) {
        UserSettings s = settings.forUser(userId);
        s.unitSystem = dto.unitSystem();
        s.avoidHighways = dto.avoidHighways();
        s.theme = dto.theme();
        s.defaultReservePct = (short) dto.defaultReservePct();
        s.defaultChargeTargetPct = (short) dto.defaultChargeTargetPct();
        s.priceHomeKwh = dto.priceHomeKwh();
        s.priceAcKwh = dto.priceAcKwh();
        s.priceDcKwh = dto.priceDcKwh();
        s.currency = dto.currency();
        s.locale = dto.locale();
        return SettingsDto.of(s);
    }

    /** Deletes the account; trips, vehicles and places go with it (ON DELETE CASCADE). */
    @Transactional
    public void delete(UUID userId, String currentPassword) {
        User user = load(userId);
        requirePassword(user, currentPassword);
        users.delete(user);
    }

    private User load(UUID userId) {
        User user = users.findById(userId);
        if (user == null) {
            throw new ApiException(401, "UNAUTHORIZED", "Log in to continue.");
        }
        return user;
    }

    private void requirePassword(User user, String password) {
        if (password == null || !hasher.matches(password, user.passwordHash)) {
            throw ApiException.field(400, "WRONG_PASSWORD", "currentPassword", "The current password is wrong.");
        }
    }
}
