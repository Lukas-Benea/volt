package at.volt3.planning.core;

import java.util.List;

/**
 * Result of planning one strategy.
 *
 * @param driveSeconds    route driving time plus detours to stations
 * @param chargeSeconds   time spent charging
 * @param overheadSeconds per-stop overhead
 * @param energyKwh       energy taken from the battery for the whole trip, detours included
 * @param strandedAtKm    for {@link Status#UNREACHABLE}: where the car would run below the reserve
 * @param lastReachable   for {@link Status#UNREACHABLE}: the farthest station the plan can reach, or null
 */
public record PlanOutcome(
        Strategy strategy,
        Status status,
        List<PlannedStop> stops,
        int arrivalSocPct,
        double driveSeconds,
        double chargeSeconds,
        double overheadSeconds,
        double energyKwh,
        boolean startBelowReserve,
        Double strandedAtKm,
        CandidateStation lastReachable) {

    public enum Status { NO_CHARGING_NEEDED, OK, UNREACHABLE }

    public double totalSeconds() {
        return driveSeconds + chargeSeconds + overheadSeconds;
    }
}
