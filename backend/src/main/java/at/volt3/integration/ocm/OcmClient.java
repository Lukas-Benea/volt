package at.volt3.integration.ocm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** OpenChargeMap POI search along an encoded polyline corridor. */
@RegisterRestClient(configKey = "ocm")
public interface OcmClient {

    @GET
    @Path("/v3/poi")
    @Produces(MediaType.APPLICATION_JSON)
    List<Poi> alongPolyline(
            @HeaderParam("X-API-Key") String apiKey,
            @QueryParam("polyline") String polyline,
            @QueryParam("distance") double distanceKm,
            @QueryParam("distanceunit") String unit,
            @QueryParam("maxresults") int maxResults,
            @QueryParam("compact") boolean compact,
            @QueryParam("verbose") boolean verbose,
            @QueryParam("output") String output);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Poi(
            @JsonProperty("ID") long id,
            @JsonProperty("StatusTypeID") Integer statusTypeId,
            @JsonProperty("UsageCost") String usageCost,
            @JsonProperty("AddressInfo") Address address,
            @JsonProperty("OperatorInfo") Operator operator,
            @JsonProperty("Connections") List<Connection> connections) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Address(
            @JsonProperty("Title") String title,
            @JsonProperty("AddressLine1") String line1,
            @JsonProperty("Town") String town,
            @JsonProperty("Latitude") double latitude,
            @JsonProperty("Longitude") double longitude) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Operator(@JsonProperty("Title") String title) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Connection(
            @JsonProperty("ConnectionTypeID") Integer connectionTypeId,
            @JsonProperty("PowerKW") Double powerKw,
            @JsonProperty("Quantity") Integer quantity,
            @JsonProperty("StatusTypeID") Integer statusTypeId) {}
}
