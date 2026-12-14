package at.volt3.integration.ors;

import at.volt3.integration.Upstream;
import com.fasterxml.jackson.databind.JsonNode;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class GeocodingGateway {

    private static final Logger LOG = Logger.getLogger(GeocodingGateway.class);

    @Inject
    @RestClient
    OrsClient ors;

    @ConfigProperty(name = "volt.ors.api-key")
    String apiKey;

    /**
     * @param label     full text shown in the list ("Linz, Upper Austria, Austria")
     * @param name      the main part ("Linz")
     * @param context   the rest ("Upper Austria, Austria")
     * @param kind      ORS layer: venue, address, street, locality, region, country ...
     */
    public record Place(String label, String name, String context, String kind, double lat, double lon) {}

    @CacheResult(cacheName = "geocode")
    public List<Place> autocomplete(String text, Double focusLat, Double focusLon) {
        requireKey();
        try {
            return parse(ors.autocomplete(apiKey, text, focusLat, focusLon, 6));
        } catch (WebApplicationException | ProcessingException e) {
            LOG.warn("Geocoding failed", e);
            throw Upstream.unavailable("Place search");
        }
    }

    @CacheResult(cacheName = "geocode")
    public List<Place> reverse(double lat, double lon) {
        requireKey();
        try {
            return parse(ors.reverse(apiKey, lat, lon, 1));
        } catch (WebApplicationException | ProcessingException e) {
            LOG.warn("Reverse geocoding failed", e);
            throw Upstream.unavailable("Place search");
        }
    }

    private void requireKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw Upstream.notConfigured("OpenRouteService");
        }
    }

    private static List<Place> parse(JsonNode body) {
        List<Place> places = new ArrayList<>();
        for (JsonNode f : body.path("features")) {
            JsonNode p = f.path("properties");
            JsonNode c = f.path("geometry").path("coordinates");
            String name = p.path("name").asText("");
            List<String> context = new ArrayList<>();
            for (String key : List.of("locality", "region", "country")) {
                String v = p.path(key).asText("");
                if (!v.isBlank() && !v.equals(name) && !context.contains(v)) {
                    context.add(v);
                }
            }
            places.add(new Place(p.path("label").asText(name), name, String.join(", ", context),
                    p.path("layer").asText("place"), c.get(1).asDouble(), c.get(0).asDouble()));
        }
        return places;
    }
}
