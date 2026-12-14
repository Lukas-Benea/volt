package at.volt3.planning.core;

/**
 * Energy needed to drive a piece of road.
 *
 * <pre>
 * flat    = distanceKm * consumption/100 * temperatureFactor
 * climb   = heightGain * (mass + load) * g / 3.6e6 / driveEfficiency     (kWh)
 * regen   = heightLoss * (mass + load) * g / 3.6e6 * regenEfficiency     (kWh)
 * segment = flat + climb              when going up
 *         = max(0, flat - regen)      when going down
 * </pre>
 *
 * Downhill segments never return more energy than they cost. That ignores the small amount a long
 * descent can add to the battery and keeps the plan on the safe side; it also means energy along
 * the route only grows, so the lowest charge on a leg is always at its end.
 *
 * <p>Temperature: rated consumption holds at roughly 15 to 28 °C. Below that, heating and battery
 * chemistry cost about 1.2 % per degree (about 18 % more at 0 °C), above it air conditioning costs
 * about 1 % per degree. These are deliberately simple approximations in the range reported by
 * public winter range tests; they are not a per-model measurement.
 */
public final class EnergyModel {

    static final double G = 9.81;
    static final double LOAD_KG = 100;
    static final double DRIVE_EFFICIENCY = 0.9;
    static final double REGEN_EFFICIENCY = 0.6;
    static final double MAX_TEMPERATURE_FACTOR = 1.5;

    private EnergyModel() {}

    public static double temperatureFactor(double celsius) {
        double factor;
        if (celsius < 15) {
            factor = 1 + 0.012 * (15 - celsius);
        } else if (celsius > 28) {
            factor = 1 + 0.010 * (celsius - 28);
        } else {
            factor = 1;
        }
        return Math.min(MAX_TEMPERATURE_FACTOR, factor);
    }

    public static double segmentKwh(double distanceKm, double heightDeltaM, VehicleSpec vehicle, double tempFactor) {
        double flat = distanceKm * vehicle.consumptionKwh() / 100.0 * tempFactor;
        double potentialKwh = Math.abs(heightDeltaM) * (vehicle.massKg() + LOAD_KG) * G / 3.6e6;
        if (heightDeltaM >= 0) {
            return flat + potentialKwh / DRIVE_EFFICIENCY;
        }
        return Math.max(0, flat - potentialKwh * REGEN_EFFICIENCY);
    }

    /** Energy for driving off the route to a station (flat, same temperature). */
    public static double flatKwh(double distanceKm, VehicleSpec vehicle, double tempFactor) {
        return distanceKm * vehicle.consumptionKwh() / 100.0 * tempFactor;
    }
}
