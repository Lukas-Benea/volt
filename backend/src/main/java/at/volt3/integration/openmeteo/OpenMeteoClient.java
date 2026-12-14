package at.volt3.integration.openmeteo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** Open-Meteo hourly forecast. Free, no key. */
@RegisterRestClient(configKey = "openmeteo")
public interface OpenMeteoClient {

    @GET
    @Path("/v1/forecast")
    @Produces(MediaType.APPLICATION_JSON)
    Forecast forecast(
            @QueryParam("latitude") double lat,
            @QueryParam("longitude") double lon,
            @QueryParam("hourly") String hourly,
            @QueryParam("forecast_days") int days,
            @QueryParam("timezone") String timezone);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Forecast(Hourly hourly) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Hourly(List<String> time, @JsonProperty("temperature_2m") List<Double> temperature) {}
}
