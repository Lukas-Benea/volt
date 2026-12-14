package at.volt3.planning;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cost and CO₂ arithmetic, kept in one place so the numbers in the UI can be traced.
 *
 * <p><b>Cost.</b> Energy put into the battery at a stop, divided by the charging efficiency
 * (losses in charger and cable), times the price per kWh for AC or DC. The total adds the energy
 * that came from the starting charge at the home price.
 *
 * <p><b>CO₂ saved compared with a petrol car.</b>
 * <pre>
 * petrol kg   = km * litresPer100Km / 100 * kgCo2PerLitre
 * electric kg = batteryKwh / chargingEfficiency * gridGramsPerKwh / 1000
 * saved       = petrol - electric
 * </pre>
 * The petrol side counts tailpipe CO₂ only, the electric side counts generating the electricity.
 * Neither side includes building the car or producing the fuel; including fuel production would
 * make the petrol figure higher, so the saving shown is conservative. All factors are configured in
 * {@code application.properties} ({@code volt.co2.*}) and returned with every plan.
 */
public final class TripMath {

    public static final double CHARGING_EFFICIENCY = 0.9;

    private TripMath() {}

    public static BigDecimal chargeCost(double batteryKwh, BigDecimal pricePerKwh) {
        return pricePerKwh.multiply(BigDecimal.valueOf(batteryKwh / CHARGING_EFFICIENCY)).setScale(2, RoundingMode.HALF_UP);
    }

    public static double petrolKg(double km, double litresPer100Km, double kgPerLitre) {
        return km * litresPer100Km / 100.0 * kgPerLitre;
    }

    public static double electricKg(double batteryKwh, double gridGramsPerKwh) {
        return batteryKwh / CHARGING_EFFICIENCY * gridGramsPerKwh / 1000.0;
    }

    public static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    public static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
