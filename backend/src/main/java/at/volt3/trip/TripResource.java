package at.volt3.trip;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.trip.TripDtos.RenameRequest;
import at.volt3.trip.TripDtos.SaveTripRequest;
import at.volt3.trip.TripDtos.ShareDto;
import at.volt3.trip.TripDtos.StatsDto;
import at.volt3.trip.TripDtos.TripDto;
import at.volt3.trip.TripDtos.TripPage;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.util.UUID;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/trips")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Trips")
public class TripResource {

    @Inject
    TripService service;

    @Inject
    CurrentUser current;

    @GET
    public TripPage list(
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return service.list(current.id(), page, size);
    }

    @GET
    @Path("/stats")
    @Operation(summary = "Totals and the last twelve months")
    public StatsDto stats() {
        return service.stats(current.id());
    }

    @POST
    @Operation(summary = "Save a plan as a trip (the plan is recalculated on the server)")
    public Response save(@Valid @NotNull SaveTripRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.save(current.id(), request)).build();
    }

    @GET
    @Path("/{id}")
    public TripDto get(@PathParam("id") UUID id) {
        return service.get(current.id(), id);
    }

    @PATCH
    @Path("/{id}")
    public TripDto rename(@PathParam("id") UUID id, @Valid @NotNull RenameRequest request) {
        return service.rename(current.id(), id, request.title());
    }

    @DELETE
    @Path("/{id}")
    @ResponseStatus(204)
    public void delete(@PathParam("id") UUID id) {
        service.delete(current.id(), id);
    }

    @POST
    @Path("/{id}/share")
    @Operation(summary = "Create a read-only link")
    public ShareDto share(@PathParam("id") UUID id) {
        return service.share(current.id(), id);
    }

    @DELETE
    @Path("/{id}/share")
    @ResponseStatus(204)
    @Operation(summary = "Turn the read-only link off")
    public void unshare(@PathParam("id") UUID id) {
        service.unshare(current.id(), id);
    }

    @GET
    @Path("/{id}/export.gpx")
    @Produces("application/gpx+xml")
    public Response gpx(@PathParam("id") UUID id) {
        TripService.Gpx gpx = service.gpx(current.id(), id);
        return Response.ok(gpx.content())
                .header("Content-Disposition", "attachment; filename=\"" + gpx.fileName() + "\"")
                .build();
    }
}
