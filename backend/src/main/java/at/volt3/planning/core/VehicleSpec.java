package at.volt3.planning.core;

import java.util.Set;

/**
 * What the planner needs to know about a car.
 *
 * @param usableKwh       usable (net) battery capacity, the 100 % reference
 * @param consumptionKwh  consumption per 100 km on flat road at mild temperature
 * @param maxDcKw         peak DC charging power; 0 if the car cannot charge DC
 * @param maxAcKw         onboard AC charger power
 */
public record VehicleSpec(
        double usableKwh,
        double consumptionKwh,
        double maxDcKw,
        double maxAcKw,
        int massKg,
        Set<Connector> connectors) {

    public double kwhPerPercent() {
        return usableKwh / 100.0;
    }
}
