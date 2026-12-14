package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Picks charging stops along a route.
 *
 * <p>Nodes are the start, every candidate station (sorted by route position) and the destination.
 * A state is "arrived at node i with s % charge" (s in whole percent). From each state we try every
 * later node j: at a station we charge exactly enough to reach j without dropping below the reserve,
 * but never above the strategy's cap. Because edges only go forward, the states form a directed
 * acyclic graph and one pass in route order finds the best plan:
 *
 * <ul>
 *   <li>{@link Strategy#FEWEST_STOPS}: fewest stops, then shortest total time; cap at least 90 %.</li>
 *   <li>{@link Strategy#EARLIEST_ARRIVAL}: shortest total time (drive + detours + charging + per-stop
 *       overhead); cap is the user's charge target, usually 80 %.</li>
 * </ul>
 *
 * <p>Unlike a greedy "drive until low, take the nearest station" rule, this never picks a station
 * that leads into a gap the car cannot cross. It is exact for the model, which itself is an
 * approximation (see {@link EnergyModel} and {@link ChargingCurve}).
 *
 * <p>If the start charge is already below the reserve, the first leg may go down to
 * {@value #HARD_MIN_PCT} % so the car can still reach the first station; the outcome flags it.
 */
public final class ChargingPlanner {

    static final int HARD_MIN_PCT = 3;
    private static final double INF = Double.POSITIVE_INFINITY;

    private ChargingPlanner() {}

    public static PlanOutcome plan(
            RouteProfile route,
            VehicleSpec vehicle,
            List<CandidateStation> candidates,
            PlanParameters params,
            Strategy strategy) {

        int n = candidates.size();
        int nodes = n + 2;
        int dest = n + 1;
        double[] km = new double[nodes];
        double[] detour = new double[nodes];
        for (int i = 0; i < n; i++) {
            km[i + 1] = candidates.get(i).routeKm();
            detour[i + 1] = candidates.get(i).detourKm();
        }
        km[dest] = route.lengthKm();

        int start = clamp(params.startSocPct());
        int reserve = params.reservePct();
        int cap = Math.min(100, params.capFor(strategy));
        boolean startBelowReserve = start < reserve;
        double usable = vehicle.usableKwh();
        double tempFactor = route.temperatureFactor();

        double[][] time = new double[nodes][101];
        int[][] stops = new int[nodes][101];
        int[][] prevNode = new int[nodes][101];
        int[][] prevSoc = new int[nodes][101];
        int[][] prevDepart = new int[nodes][101];
        for (double[] row : time) {
            Arrays.fill(row, INF);
        }
        time[0][start] = 0;

        boolean[] reached = new boolean[nodes];
        reached[0] = true;

        for (int i = 0; i < dest; i++) {
            for (int a = 0; a <= 100; a++) {
                if (time[i][a] == INF) {
                    continue;
                }
                boolean atStart = i == 0;
                int limit = atStart ? a : cap;
                int floor = atStart && startBelowReserve ? HARD_MIN_PCT : reserve;
                CandidateStation from = atStart ? null : candidates.get(i - 1);

                for (int j = i + 1; j < nodes; j++) {
                    double routeKwh = route.kwhBetween(km[i], km[j]);
                    if (routeKwh / usable * 100 > limit) {
                        break; // every later node is farther away
                    }
                    double legKwh = routeKwh
                            + EnergyModel.flatKwh(detour[i], vehicle, tempFactor)
                            + EnergyModel.flatKwh(detour[j], vehicle, tempFactor);
                    double drawPct = legKwh / usable * 100;

                    int depart;
                    double chargeSeconds = 0;
                    if (atStart) {
                        depart = a;
                        if (a - drawPct < floor) {
                            continue;
                        }
                    } else {
                        int needed = (int) Math.ceil(floor + drawPct);
                        depart = Math.max(a, needed);
                        if (depart > cap || depart <= a) {
                            // Unreachable from here, or a stop without charging (skipping it is better).
                            continue;
                        }
                        chargeSeconds = ChargingCurve.seconds(a, depart, vehicle, from.powerKw(), from.dc());
                        if (chargeSeconds == INF) {
                            continue;
                        }
                    }
                    int arrive = Math.max(0, (int) Math.floor(depart - drawPct + 1e-9));
                    double t = time[i][a]
                            + route.secondsBetween(km[i], km[j])
                            + detourSeconds(detour[i], params)
                            + detourSeconds(detour[j], params)
                            + chargeSeconds
                            + (atStart ? 0 : params.stopOverheadSeconds());
                    int s = stops[i][a] + (atStart ? 0 : 1);

                    if (better(strategy, s, t, stops[j][arrive], time[j][arrive])) {
                        time[j][arrive] = t;
                        stops[j][arrive] = s;
                        prevNode[j][arrive] = i;
                        prevSoc[j][arrive] = a;
                        prevDepart[j][arrive] = depart;
                        reached[j] = true;
                    }
                }
            }
        }

        int bestSoc = -1;
        for (int s = 100; s >= 0; s--) {
            if (time[dest][s] == INF) {
                continue;
            }
            if (bestSoc < 0 || better(strategy, stops[dest][s], time[dest][s], stops[dest][bestSoc], time[dest][bestSoc])) {
                bestSoc = s;
            }
        }

        if (bestSoc < 0) {
            return unreachable(route, vehicle, candidates, params, strategy, km, detour, reached, start, cap,
                    startBelowReserve);
        }

        List<PlannedStop> planned = new ArrayList<>();
        double detourKm = 0;
        int node = dest;
        int soc = bestSoc;
        while (node != 0) {
            int p = prevNode[node][soc];
            int pSoc = prevSoc[node][soc];
            int depart = prevDepart[node][soc];
            if (p != 0) {
                CandidateStation c = candidates.get(p - 1);
                double seconds = ChargingCurve.seconds(pSoc, depart, vehicle, c.powerKw(), c.dc());
                planned.add(new PlannedStop(c, pSoc, depart, seconds, (depart - pSoc) * vehicle.kwhPerPercent()));
                detourKm += 2 * c.detourKm();
            }
            node = p;
            soc = pSoc;
        }
        Collections.reverse(planned);

        double chargeSeconds = planned.stream().mapToDouble(PlannedStop::chargeSeconds).sum();
        double overhead = planned.size() * params.stopOverheadSeconds();
        double drive = route.durationSeconds() + detourKm / params.detourSpeedKmh() * 3600;
        double energy = route.totalKwh() + EnergyModel.flatKwh(detourKm, vehicle, tempFactor);

        return new PlanOutcome(
                strategy,
                planned.isEmpty() ? PlanOutcome.Status.NO_CHARGING_NEEDED : PlanOutcome.Status.OK,
                List.copyOf(planned),
                bestSoc,
                drive,
                chargeSeconds,
                overhead,
                energy,
                startBelowReserve,
                null,
                null);
    }

    private static PlanOutcome unreachable(
            RouteProfile route, VehicleSpec vehicle, List<CandidateStation> candidates, PlanParameters params,
            Strategy strategy, double[] km, double[] detour, boolean[] reached, int start, int cap,
            boolean startBelowReserve) {
        int last = 0;
        for (int i = 1; i < reached.length - 1; i++) {
            if (reached[i]) {
                last = i;
            }
        }
        double tempFactor = route.temperatureFactor();
        int floor = startBelowReserve && last == 0 ? HARD_MIN_PCT : params.reservePct();
        double fromSoc = last == 0 ? start : cap;
        double budget = Math.max(0, (fromSoc - floor) * vehicle.kwhPerPercent()
                - EnergyModel.flatKwh(detour[last], vehicle, tempFactor));
        double strandedAt = route.reachKm(km[last], budget);
        return new PlanOutcome(
                strategy,
                PlanOutcome.Status.UNREACHABLE,
                List.of(),
                0,
                route.durationSeconds(),
                0,
                0,
                route.totalKwh(),
                startBelowReserve,
                Math.round(strandedAt * 10) / 10.0,
                last == 0 ? null : candidates.get(last - 1));
    }

    private static boolean better(Strategy strategy, int stops, double time, int otherStops, double otherTime) {
        if (otherTime == INF) {
            return true;
        }
        if (strategy == Strategy.FEWEST_STOPS) {
            if (stops != otherStops) {
                return stops < otherStops;
            }
            return time < otherTime - 1e-6;
        }
        if (Math.abs(time - otherTime) > 1e-6) {
            return time < otherTime;
        }
        return stops < otherStops;
    }

    private static double detourSeconds(double detourKm, PlanParameters params) {
        return detourKm / params.detourSpeedKmh() * 3600;
    }

    private static int clamp(int pct) {
        return Math.max(0, Math.min(100, pct));
    }
}
