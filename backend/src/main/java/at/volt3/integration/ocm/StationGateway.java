package at.volt3.integration.ocm;

import at.volt3.integration.Upstream;
import at.volt3.planning.core.Connector;
import at.volt3.planning.core.GeoMath;
import at.volt3.planning.core.Polyline;
import at.volt3.planning.core.RoutePoint;
import at.volt3.planning.core.Station;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

/**
 * Charging stations within a corridor around the route. Long routes are split into chunks so the
 * encoded polyline stays short enough for a query string.
 */
@ApplicationScoped
public class StationGateway {

    private static final Logger LOG = Logger.getLogger(StationGateway.class);

    static final double CHUNK_KM = 200;
    static final int MAX_POINTS_PER_CHUNK = 120;
    static final int MAX_RESULTS_PER_CHUNK = 400;
    /** Not operational, planned, removed. */
    static final Set<Integer> UNUSABLE_STATUS = Set.of(100, 150, 200, 210);

    @Inject
    @RestClient
    OcmClient ocm;

    @Inject
    StationGateway self;

    @ConfigProperty(name = "volt.ocm.api-key")
    String apiKey;

    public List<Station> alongRoute(List<RoutePoint> route, double corridorKm) {
        if (apiKey == null || apiKey.isBlank()) {
            throw Upstream.notConfigured("OpenChargeMap");
        }
        Map<Long, Station> byId = new LinkedHashMap<>();
        for (String chunk : chunks(route)) {
            for (Station s : self.chunk(chunk, corridorKm)) {
                byId.putIfAbsent(s.id(), s);
            }
        }
        return new ArrayList<>(byId.values());
    }

    @CacheResult(cacheName = "stations")
    public List<Station> chunk(String encodedPolyline, double corridorKm) {
        try {
            return ocm.alongPolyline(apiKey, encodedPolyline, corridorKm, "KM", MAX_RESULTS_PER_CHUNK,
                            false, false, "json")
                    .stream()
                    .filter(p -> p.statusTypeId() == null || !UNUSABLE_STATUS.contains(p.statusTypeId()))
                    .map(StationGateway::toStation)
                    .filter(s -> !s.connections().isEmpty())
                    .toList();
        } catch (WebApplicationException | ProcessingException e) {
            LOG.warn("OpenChargeMap request failed", e);
            throw Upstream.unavailable("OpenChargeMap");
        }
    }

    static List<String> chunks(List<RoutePoint> route) {
        List<String> result = new ArrayList<>();
        List<RoutePoint> current = new ArrayList<>();
        double km = 0;
        for (int i = 0; i < route.size(); i++) {
            RoutePoint p = route.get(i);
            if (!current.isEmpty()) {
                RoutePoint prev = current.getLast();
                km += GeoMath.haversineKm(prev.lat(), prev.lon(), p.lat(), p.lon());
            }
            current.add(p);
            if (km >= CHUNK_KM || i == route.size() - 1) {
                result.add(Polyline.encode(simplifyTo(current, MAX_POINTS_PER_CHUNK)));
                current = new ArrayList<>(List.of(p));
                km = 0;
            }
        }
        return result;
    }

    private static List<RoutePoint> simplifyTo(List<RoutePoint> points, int maxPoints) {
        double tolerance = 0.2;
        List<RoutePoint> simplified = Polyline.simplify(points, tolerance);
        while (simplified.size() > maxPoints) {
            tolerance *= 1.6;
            simplified = Polyline.simplify(points, tolerance);
        }
        return simplified;
    }

    private static Station toStation(OcmClient.Poi poi) {
        List<Station.Connection> connections = new ArrayList<>();
        if (poi.connections() != null) {
            for (OcmClient.Connection c : poi.connections()) {
                if (c.connectionTypeId() == null || c.powerKw() == null || c.powerKw() <= 0) {
                    continue;
                }
                if (c.statusTypeId() != null && UNUSABLE_STATUS.contains(c.statusTypeId())) {
                    continue;
                }
                Connector connector = Connector.fromOcmId(c.connectionTypeId());
                if (connector != null) {
                    connections.add(new Station.Connection(connector, c.powerKw(),
                            c.quantity() == null ? 1 : c.quantity()));
                }
            }
        }
        OcmClient.Address a = poi.address();
        String address = a == null ? null : join(a.line1(), a.town());
        return new Station(poi.id(),
                a == null || a.title() == null ? "Charging station" : a.title(),
                poi.operator() == null ? null : poi.operator().title(),
                address,
                a == null ? 0 : a.latitude(),
                a == null ? 0 : a.longitude(),
                connections,
                poi.usageCost());
    }

    private static String join(String a, String b) {
        if (a == null || a.isBlank()) {
            return b;
        }
        return b == null || b.isBlank() ? a : a + ", " + b;
    }
}
