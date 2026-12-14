package at.volt3.common.security;

import at.volt3.common.error.ApiException;
import io.vertx.core.http.HttpServerRequest;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Sliding one-minute window per client IP and bucket. In memory, which is enough for a single
 * instance; a shared store would be needed when scaling out.
 */
@ApplicationScoped
public class RateLimiter {

    private static final long WINDOW_MS = 60_000;

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    @ConfigProperty(name = "volt.rate-limit.enabled", defaultValue = "true")
    boolean enabled;

    public void check(String bucket, HttpServerRequest request, int perMinute) {
        if (!enabled) {
            return;
        }
        String ip = request.remoteAddress() == null ? "unknown" : request.remoteAddress().host();
        long now = clock.millis();
        Deque<Long> window = hits.computeIfAbsent(bucket + ':' + ip, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > WINDOW_MS) {
                window.pollFirst();
            }
            if (window.size() >= perMinute) {
                throw new ApiException(429, "RATE_LIMITED", "Too many attempts. Wait a minute and try again.");
            }
            window.addLast(now);
        }
    }
}
