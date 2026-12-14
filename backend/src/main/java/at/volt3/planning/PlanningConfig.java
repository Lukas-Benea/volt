package at.volt3.planning;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithName;

/** Planning assumptions from {@code volt.planning.*} and {@code volt.co2.*}. */
public final class PlanningConfig {

    private PlanningConfig() {}

    @ConfigMapping(prefix = "volt.planning")
    public interface Planning {
        @WithName("corridor-km")
        double corridorKm();

        @WithName("stop-overhead-minutes")
        int stopOverheadMinutes();
    }

    @ConfigMapping(prefix = "volt.co2")
    public interface Co2 {
        @WithName("petrol-litres-per-100km")
        double petrolLitresPer100km();

        @WithName("petrol-kg-per-litre")
        double petrolKgPerLitre();

        @WithName("grid-g-per-kwh")
        double gridGPerKwh();
    }
}
