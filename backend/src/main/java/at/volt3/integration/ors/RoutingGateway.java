package at.volt3.integration.ors;

import at.volt3.common.error.ApiException;
import at.volt3.integration.GeoPoint;
import at.volt3.integration.Upstream;
import at.volt3.planning.core.RoutePoint;
import com.fasterxml.jackson.databind.JsonNode;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class RoutingGateway {

    private static final Logger LOG = Logger.getLogger(RoutingGateway.class);
    /** City centres like Venice have no road at the exact point; snap to one within 5 km. */
    static final int SNAP_RADIUS_M = 5000;

    @Inject
    @RestClient
    OrsClient ors;

    @ConfigProperty(name = "volt.ors.api-key")
    String apiKey;

    public record RouteResult(List<RoutePoint> points, double distanceM, double durationS) {}

    /** Driving route through all points in order, with elevation per point. */
    @CacheResult(cacheName = "route")
    public RouteResult route(List<GeoPoint> stops, boolean avoidHighways) {
        if (apiKey == null || apiKey.isBlank()) {
            throw Upstream.notConfigured("OpenRouteService");
        }
        List<double[]> coords = stops.stream().map(p -> new double[] {p.lon(), p.lat()}).toList();
        Map<String, Object> options = avoidHighways ? Map.of("avoid_features", List.of("highways")) : Map.of();
        JsonNode body;
        try {
            List<Integer> radiuses = coords.stream().map(c -> SNAP_RADIUS_M).toList();
            body = ors.directions(apiKey, new OrsClient.DirectionsRequest(coords, radiuses, true, false, options));
        } catch (WebApplicationException e) {
            throw mapError(e);
        } catch (ProcessingException e) {
            LOG.warn("OpenRouteService not reachable", e);
            throw Upstream.unavailable("OpenRouteService");
        }
        JsonNode feature = body.path("features").path(0);
        JsonNode summary = feature.path("properties").path("summary");
        List<RoutePoint> points = new ArrayList<>();
        for (JsonNode c : feature.path("geometry").path("coordinates")) {
            points.add(new RoutePoint(c.get(1).asDouble(), c.get(0).asDouble(), c.path(2).asDouble(0)));
        }
        if (points.size() < 2) {
            throw new ApiException(422, "ROUTE_NOT_FOUND", "No route was found between these places.");
        }
        return new RouteResult(points, summary.path("distance").asDouble(), summary.path("duration").asDouble());
    }

    private ApiException mapError(WebApplicationException e) {
        int status = e.getResponse().getStatus();
        int code = 0;
        try {
            code = e.getResponse().readEntity(JsonNode.class).path("error").path("code").asInt();
        } catch (RuntimeException ignored) {
            // body was not JSON
        }
        LOG.warnf("OpenRouteService returned %d (code %d)", status, code);
        if (code == 2004) {
            return new ApiException(422, "ROUTE_TOO_LONG", "This route is longer than the routing service allows.");
        }
        if (code == 2009 || code == 2010 || status == 404) {
            return new ApiException(422, "ROUTE_NOT_FOUND",
                    "No road route was found. Check that start and destination are reachable by car.");
        }
        if (status == 401 || status == 403) {
            return new ApiException(503, "INTEGRATION_NOT_CONFIGURED", "The routing API key was rejected.");
        }
        if (status == 429) {
            return new ApiException(503, "UPSTREAM_QUOTA", "The routing service quota is used up for now. Try again later.");
        }
        return Upstream.unavailable("OpenRouteService");
    }
}
