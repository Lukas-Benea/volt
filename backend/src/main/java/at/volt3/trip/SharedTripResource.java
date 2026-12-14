package at.volt3.trip;

import at.volt3.trip.TripDtos.TripDto;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/shared")
@PermitAll
@Tag(name = "Trips")
public class SharedTripResource {

    @Inject
    TripService service;

    @GET
    @Path("/{token}")
    @Operation(summary = "Read-only view of a shared trip, no login needed")
    public TripDto get(@PathParam("token") @Pattern(regexp = "[A-Za-z0-9_-]{16,32}") String token) {
        return service.shared(token);
    }
}
