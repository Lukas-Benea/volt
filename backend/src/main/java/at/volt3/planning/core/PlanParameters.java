package at.volt3.planning.core;

/**
 * @param startSocPct         charge when leaving
 * @param reservePct          never plan to arrive anywhere below this
 * @param chargeTargetPct     highest charge to plan for with {@link Strategy#EARLIEST_ARRIVAL}
 * @param stopOverheadSeconds time per stop for leaving the road, parking, plugging in
 * @param detourSpeedKmh      average speed on the way from the route to a station
 */
public record PlanParameters(
        int startSocPct,
        int reservePct,
        int chargeTargetPct,
        double stopOverheadSeconds,
        double detourSpeedKmh) {

    public static final int FEWEST_STOPS_MIN_TARGET = 90;

    public int capFor(Strategy strategy) {
        return strategy == Strategy.FEWEST_STOPS
                ? Math.max(chargeTargetPct, FEWEST_STOPS_MIN_TARGET)
                : chargeTargetPct;
    }
}
