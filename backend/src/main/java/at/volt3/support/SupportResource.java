package at.volt3.support;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.common.security.RateLimiter;
import at.volt3.support.SupportDtos.TicketDto;
import at.volt3.support.SupportDtos.TicketRequest;
import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/support/tickets")
@Tag(name = "Support")
public class SupportResource {

    @Inject
    SupportService service;

    @Inject
    CurrentUser current;

    @Inject
    RateLimiter rateLimiter;

    @ConfigProperty(name = "volt.rate-limit.support-per-minute", defaultValue = "5")
    int perMinute;

    /** Works with and without login; a logged-in user's ticket is linked to the account. */
    @POST
    @PermitAll
    public Response create(@Valid @NotNull TicketRequest request, @Context HttpServerRequest http) {
        rateLimiter.check("support", http, perMinute);
        TicketDto ticket = service.create(current.isAuthenticated() ? current.id() : null, request);
        return Response.status(Response.Status.CREATED).entity(ticket).build();
    }

    @GET
    @RolesAllowed(TokenService.ROLE_USER)
    public List<TicketDto> mine() {
        return service.mine(current.id());
    }
}
