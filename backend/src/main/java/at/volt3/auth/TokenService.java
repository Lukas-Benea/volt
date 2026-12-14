package at.volt3.auth;

import at.volt3.user.User;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class TokenService {

    public static final String ROLE_USER = "user";

    @ConfigProperty(name = "smallrye.jwt.new-token.lifespan", defaultValue = "43200")
    long lifespanSeconds;

    public IssuedToken issue(User user) {
        Instant expiresAt = Instant.now().plus(Duration.ofSeconds(lifespanSeconds));
        String token = Jwt.subject(user.id.toString())
                .upn(user.email)
                .groups(Set.of(ROLE_USER))
                .expiresAt(expiresAt)
                .sign();
        return new IssuedToken(token, expiresAt);
    }

    public record IssuedToken(String token, Instant expiresAt) {}
}
