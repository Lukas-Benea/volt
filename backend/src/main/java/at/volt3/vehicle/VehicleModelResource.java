package at.volt3.vehicle;

import at.volt3.vehicle.VehicleDtos.VehicleModelDto;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/vehicle-models")
@PermitAll
@Tag(name = "Garage")
public class VehicleModelResource {

    @Inject
    VehicleService service;

    @GET
    public List<VehicleModelDto> search(@QueryParam("q") String query) {
        return service.models(query);
    }
}
