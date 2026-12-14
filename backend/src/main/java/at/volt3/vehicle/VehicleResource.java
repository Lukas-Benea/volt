package at.volt3.vehicle;

import at.volt3.auth.TokenService;
import at.volt3.common.security.CurrentUser;
import at.volt3.vehicle.VehicleDtos.SocRequest;
import at.volt3.vehicle.VehicleDtos.VehicleDto;
import at.volt3.vehicle.VehicleDtos.VehicleRequest;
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

@Path("/vehicles")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Garage")
public class VehicleResource {

    @Inject
    VehicleService service;

    @Inject
    CurrentUser current;

    @GET
    public List<VehicleDto> list() {
        return service.list(current.id());
    }

    @POST
    public Response create(@Valid @NotNull VehicleRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(current.id(), request)).build();
    }

    @PUT
    @Path("/{id}")
    public VehicleDto update(@PathParam("id") UUID id, @Valid @NotNull VehicleRequest request) {
        return service.update(current.id(), id, request);
    }

    @PUT
    @Path("/{id}/soc")
    public VehicleDto updateSoc(@PathParam("id") UUID id, @Valid @NotNull SocRequest request) {
        return service.updateSoc(current.id(), id, request.socPct());
    }

    @DELETE
    @Path("/{id}")
    @ResponseStatus(204)
    public void delete(@PathParam("id") UUID id) {
        service.delete(current.id(), id);
    }

    @POST
    @Path("/{id}/activate")
    public VehicleDto activate(@PathParam("id") UUID id) {
        return service.activate(current.id(), id);
    }
}
