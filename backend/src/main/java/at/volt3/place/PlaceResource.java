package at.volt3.place;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.place.PlaceDtos.PlaceDto;
import at.volt3.place.PlaceDtos.PlaceRequest;
import at.volt3.place.PlaceDtos.RecentSearchDto;
import at.volt3.place.PlaceDtos.RecentSearchRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Places")
public class PlaceResource {

    @Inject
    PlaceService service;

    @Inject
    CurrentUser current;

    @GET
    @Path("places")
    public List<PlaceDto> list() {
        return service.list(current.id());
    }

    @POST
    @Path("places")
    public Response create(@Valid @NotNull PlaceRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(current.id(), request)).build();
    }

    @PUT
    @Path("places/{id}")
    public PlaceDto update(@PathParam("id") UUID id, @Valid @NotNull PlaceRequest request) {
        return service.update(current.id(), id, request);
    }

    @DELETE
    @Path("places/{id}")
    @ResponseStatus(204)
    public void delete(@PathParam("id") UUID id) {
        service.delete(current.id(), id);
    }

    @GET
    @Path("recent-searches")
    public List<RecentSearchDto> recent() {
        return service.recent(current.id());
    }

    @POST
    @Path("recent-searches")
    public RecentSearchDto addRecent(@Valid @NotNull RecentSearchRequest request) {
        return service.addRecent(current.id(), request);
    }

    @DELETE
    @Path("recent-searches")
    @ResponseStatus(204)
    public void clearRecent() {
        service.clearRecent(current.id());
    }
}
