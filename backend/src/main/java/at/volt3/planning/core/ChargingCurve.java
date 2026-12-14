package at.volt3.planning.core;

/**
 * How long charging takes. DC power is not constant: cars draw full power up to about 50 %, then
 * taper. We integrate in 1 % steps over a generic curve:
 *
 * <pre>
 * state of charge   share of peak power
 *   0 to 50 %       100 %
 *  50 to 70 %        80 %
 *  70 to 80 %        55 %
 *  80 to 100 %       30 %
 * </pre>
 *
 * Peak power is the lower of station and car. AC charging is limited by the onboard charger and
 * stays flat. Real curves differ per model; this generic one is close enough to compare stops and
 * shows why charging past 80 % rarely pays off on a trip.
 */
public final class ChargingCurve {

    private ChargingCurve() {}

    static double dcShare(int socPct) {
        if (socPct < 50) {
            return 1.0;
        }
        if (socPct < 70) {
            return 0.8;
        }
        if (socPct < 80) {
            return 0.55;
        }
        return 0.3;
    }

    /** Seconds to charge from {@code fromPct} to {@code toPct}; infinite if no power is available. */
    public static double seconds(int fromPct, int toPct, VehicleSpec vehicle, double stationKw, boolean dc) {
        if (toPct <= fromPct) {
            return 0;
        }
        double peak = dc ? Math.min(stationKw, vehicle.maxDcKw()) : Math.min(stationKw, vehicle.maxAcKw());
        if (peak <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        double kwhPerPercent = vehicle.kwhPerPercent();
        double seconds = 0;
        for (int soc = Math.max(0, fromPct); soc < Math.min(100, toPct); soc++) {
            double power = dc ? peak * dcShare(soc) : peak;
            seconds += kwhPerPercent / power * 3600;
        }
        return seconds;
    }
}
