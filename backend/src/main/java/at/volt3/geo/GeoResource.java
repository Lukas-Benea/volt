package at.volt3.geo;

import at.volt3.auth.TokenService;
import at.volt3.integration.ors.GeocodingGateway;
import at.volt3.integration.ors.GeocodingGateway.Place;
import at.volt3.integration.otm.PoiGateway;
import at.volt3.integration.otm.PoiGateway.Poi;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Place search and points of interest, proxied so the browser never sees an API key. */
@Path("/")
@RolesAllowed(TokenService.ROLE_USER)
@Tag(name = "Places")
public class GeoResource {

    @Inject
    GeocodingGateway geocoding;

    @Inject
    PoiGateway pois;

    @GET
    @Path("geo/autocomplete")
    @Operation(summary = "Suggest places while typing")
    public List<Place> autocomplete(
            @QueryParam("q") @NotBlank @Size(min = 3, max = 120) String query,
            @QueryParam("lat") @DecimalMin("-90") @DecimalMax("90") Double lat,
            @QueryParam("lon") @DecimalMin("-180") @DecimalMax("180") Double lon) {
        Double focusLat = lat == null ? null : Math.round(lat * 100) / 100.0;
        Double focusLon = lon == null ? null : Math.round(lon * 100) / 100.0;
        return geocoding.autocomplete(query.trim(), focusLat, focusLon);
    }

    @GET
    @Path("geo/reverse")
    @Operation(summary = "Name the place at a coordinate")
    public List<Place> reverse(
            @QueryParam("lat") @DecimalMin("-90") @DecimalMax("90") double lat,
            @QueryParam("lon") @DecimalMin("-180") @DecimalMax("180") double lon) {
        return geocoding.reverse(Math.round(lat * 10000) / 10000.0, Math.round(lon * 10000) / 10000.0);
    }

    @GET
    @Path("pois")
    @Operation(summary = "Places to visit near a charging stop")
    public List<Poi> pois(
            @QueryParam("lat") @DecimalMin("-90") @DecimalMax("90") double lat,
            @QueryParam("lon") @DecimalMin("-180") @DecimalMax("180") double lon,
            @QueryParam("radius") @DefaultValue("1500") @Min(200) @Max(5000) int radius) {
        return pois.near(lat, lon, radius);
    }
}
