package at.volt3.auth;

import at.volt3.auth.AuthDtos.AuthResponse;
import at.volt3.auth.AuthDtos.LoginRequest;
import at.volt3.auth.AuthDtos.RegisterRequest;
import at.volt3.common.error.ApiException;
import at.volt3.user.User;
import at.volt3.user.UserDtos.UserDto;
import at.volt3.user.UserRepository;
import at.volt3.user.UserSettings;
import at.volt3.user.UserSettingsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AuthService {

    @Inject
    UserRepository users;

    @Inject
    UserSettingsRepository settings;

    @Inject
    PasswordHasher hasher;

    @Inject
    TokenService tokens;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.emailTaken(email, null)) {
            throw ApiException.field(409, "EMAIL_TAKEN", "email", "This email is already registered.");
        }
        User user = new User();
        user.email = email;
        user.displayName = req.displayName().trim();
        user.passwordHash = hasher.hash(req.password());
        users.persist(user);
        UserSettings userSettings = UserSettings.defaultsFor(user.id);
        settings.persist(userSettings);
        return respond(user, userSettings);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email().trim().toLowerCase())
                .filter(u -> hasher.matches(req.password(), u.passwordHash))
                .orElseThrow(() -> new ApiException(401, "INVALID_CREDENTIALS", "Email or password is wrong."));
        return respond(user, settings.forUser(user.id));
    }

    private AuthResponse respond(User user, UserSettings userSettings) {
        TokenService.IssuedToken token = tokens.issue(user);
        return new AuthResponse(token.token(), token.expiresAt(), UserDto.of(user, userSettings));
    }
}
