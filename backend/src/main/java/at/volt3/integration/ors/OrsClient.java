package at.volt3.integration.ors;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** OpenRouteService: directions with elevation, and Pelias-based geocoding. */
@RegisterRestClient(configKey = "ors")
public interface OrsClient {

    @POST
    @Path("/v2/directions/driving-car/geojson")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({"application/geo+json", MediaType.APPLICATION_JSON})
    JsonNode directions(@HeaderParam("Authorization") String apiKey, DirectionsRequest body);

    @GET
    @Path("/geocode/autocomplete")
    @Produces({"application/geo+json", MediaType.APPLICATION_JSON})
    JsonNode autocomplete(
            @QueryParam("api_key") String apiKey,
            @QueryParam("text") String text,
            @QueryParam("focus.point.lat") Double focusLat,
            @QueryParam("focus.point.lon") Double focusLon,
            @QueryParam("size") int size);

    @GET
    @Path("/geocode/reverse")
    @Produces({"application/geo+json", MediaType.APPLICATION_JSON})
    JsonNode reverse(
            @QueryParam("api_key") String apiKey,
            @QueryParam("point.lat") double lat,
            @QueryParam("point.lon") double lon,
            @QueryParam("size") int size);

    /** @param radiuses how far (m) each point may snap to the nearest road */
    record DirectionsRequest(List<double[]> coordinates, List<Integer> radiuses, boolean elevation,
                             boolean instructions, Map<String, Object> options) {}
}
