package at.volt3.auth;

import at.volt3.auth.AuthDtos.AuthResponse;
import at.volt3.auth.AuthDtos.LoginRequest;
import at.volt3.auth.AuthDtos.RegisterRequest;
import at.volt3.common.security.RateLimiter;
import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/auth")
@PermitAll
@Tag(name = "Auth")
public class AuthResource {

    @Inject
    AuthService auth;

    @Inject
    RateLimiter rateLimiter;

    @ConfigProperty(name = "volt.rate-limit.auth-per-minute", defaultValue = "10")
    int perMinute;

    @POST
    @Path("/register")
    @Operation(summary = "Create an account and log in")
    public Response register(@Valid @NotNull RegisterRequest request, @Context HttpServerRequest http) {
        rateLimiter.check("auth", http, perMinute);
        AuthResponse body = auth.register(request);
        return Response.status(Response.Status.CREATED).entity(body).build();
    }

    @POST
    @Path("/login")
    @Operation(summary = "Log in with email and password")
    public AuthResponse login(@Valid @NotNull LoginRequest request, @Context HttpServerRequest http) {
        rateLimiter.check("auth", http, perMinute);
        return auth.login(request);
    }
}
