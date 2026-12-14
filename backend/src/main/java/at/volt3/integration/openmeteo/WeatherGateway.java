package at.volt3.integration.openmeteo;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.OptionalDouble;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class WeatherGateway {

    private static final Logger LOG = Logger.getLogger(WeatherGateway.class);

    @Inject
    @RestClient
    OpenMeteoClient client;

    @Inject
    WeatherGateway self;

    /** Forecast temperature at the hour of {@code at}; empty if unavailable or too far ahead. */
    public OptionalDouble temperatureAt(double lat, double lon, Instant at) {
        Instant hour = at.truncatedTo(ChronoUnit.HOURS);
        try {
            return self.forecast(Math.round(lat * 10) / 10.0, Math.round(lon * 10) / 10.0, hour.toString())
                    .map(OptionalDouble::of).orElse(OptionalDouble.empty());
        } catch (RuntimeException e) {
            // Not cached, so the next plan tries again.
            LOG.warn("Open-Meteo request failed", e);
            return OptionalDouble.empty();
        }
    }

    @CacheResult(cacheName = "weather")
    public Optional<Double> forecast(double lat, double lon, String isoHour) {
        OpenMeteoClient.Hourly hourly = client.forecast(lat, lon, "temperature_2m", 16, "UTC").hourly();
        String wanted = LocalDateTime.ofInstant(Instant.parse(isoHour), ZoneOffset.UTC).toString().substring(0, 13);
        for (int i = 0; i < hourly.time().size(); i++) {
            if (hourly.time().get(i).startsWith(wanted)) {
                return Optional.ofNullable(hourly.temperature().get(i));
            }
        }
        return Optional.empty();
    }
}
