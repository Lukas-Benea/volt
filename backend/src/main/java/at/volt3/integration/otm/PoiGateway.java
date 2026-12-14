package at.volt3.integration.otm;

import at.volt3.integration.Upstream;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class PoiGateway {

    private static final Logger LOG = Logger.getLogger(PoiGateway.class);
    static final String KINDS = "interesting_places,foods,shops";

    @Inject
    @RestClient
    OtmClient otm;

    @ConfigProperty(name = "volt.otm.api-key")
    String apiKey;

    /** @param category first OpenTripMap kind, simplified for icons (food, museum, nature, ...) */
    public record Poi(String id, String name, String category, int distanceM, double lat, double lon) {}

    @CacheResult(cacheName = "pois")
    public List<Poi> near(double lat, double lon, int radiusM) {
        if (apiKey == null || apiKey.isBlank()) {
            throw Upstream.notConfigured("OpenTripMap");
        }
        try {
            return otm.radius(apiKey, radiusM, round(lat), round(lon), KINDS, "2", 15, "json").stream()
                    .filter(p -> p.name() != null && !p.name().isBlank() && p.point() != null)
                    .map(p -> new Poi(p.xid(), p.name(), category(p.kinds()),
                            p.dist() == null ? 0 : (int) Math.round(p.dist()), p.point().lat(), p.point().lon()))
                    .limit(10)
                    .toList();
        } catch (WebApplicationException | ProcessingException e) {
            LOG.warn("OpenTripMap request failed", e);
            throw Upstream.unavailable("OpenTripMap");
        }
    }

    static String category(String kinds) {
        if (kinds == null) {
            return "place";
        }
        if (kinds.contains("foods") || kinds.contains("cafes") || kinds.contains("restaurants")) {
            return "food";
        }
        if (kinds.contains("museums") || kinds.contains("cultural")) {
            return "culture";
        }
        if (kinds.contains("natural") || kinds.contains("view_points") || kinds.contains("gardens")) {
            return "nature";
        }
        if (kinds.contains("shops")) {
            return "shop";
        }
        if (kinds.contains("historic") || kinds.contains("architecture") || kinds.contains("religion")) {
            return "sight";
        }
        return "place";
    }

    /** Rounded to about 100 m so nearby requests share one cache entry. */
    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }
}
