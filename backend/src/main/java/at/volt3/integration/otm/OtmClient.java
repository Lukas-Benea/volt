package at.volt3.integration.otm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** OpenTripMap places around a point. */
@RegisterRestClient(configKey = "otm")
public interface OtmClient {

    @GET
    @Path("/0.1/en/places/radius")
    @Produces(MediaType.APPLICATION_JSON)
    List<Place> radius(
            @QueryParam("apikey") String apiKey,
            @QueryParam("radius") int radiusM,
            @QueryParam("lat") double lat,
            @QueryParam("lon") double lon,
            @QueryParam("kinds") String kinds,
            @QueryParam("rate") String rate,
            @QueryParam("limit") int limit,
            @QueryParam("format") String format);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Place(String xid, String name, String kinds, Double dist, Point point) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Point(double lat, double lon) {}
}
