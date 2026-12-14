package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns raw stations into planner candidates: keeps only connections the car can use and the
 * filters allow, places each station on the route and thins out clusters.
 */
public final class StationSelector {

    /** Roads are longer than the straight line; a common rule-of-thumb factor. */
    static final double ROAD_FACTOR = 1.3;
    /** One candidate per 2 km of route is enough and keeps the search small. */
    static final double BIN_KM = 2.0;

    private StationSelector() {}

    public static List<CandidateStation> select(
            RouteProfile route,
            List<Station> stations,
            VehicleSpec vehicle,
            Set<Connector> allowed,
            double minPowerKw,
            double corridorKm) {

        Map<Long, CandidateStation> bins = new LinkedHashMap<>();
        Set<Long> seen = new java.util.HashSet<>();
        for (Station station : stations) {
            if (!seen.add(station.id())) {
                continue;
            }
            Station.Connection best = null;
            double bestPower = 0;
            for (Station.Connection c : station.connections()) {
                if (c.connector() == null || !vehicle.connectors().contains(c.connector())) {
                    continue;
                }
                if (!allowed.isEmpty() && !allowed.contains(c.connector())) {
                    continue;
                }
                if (c.powerKw() < minPowerKw) {
                    continue;
                }
                double usable = c.connector().isDc()
                        ? Math.min(c.powerKw(), vehicle.maxDcKw())
                        : Math.min(c.powerKw(), vehicle.maxAcKw());
                if (usable > bestPower) {
                    bestPower = usable;
                    best = c;
                }
            }
            if (best == null || bestPower <= 0) {
                continue;
            }
            RouteProfile.Projection p = route.project(station.lat(), station.lon());
            if (p.offRouteKm() > corridorKm) {
                continue;
            }
            CandidateStation candidate = new CandidateStation(
                    station, p.routeKm(), p.offRouteKm() * ROAD_FACTOR, best.connector(), bestPower);
            long bin = (long) Math.floor(p.routeKm() / BIN_KM);
            bins.merge(bin, candidate, StationSelector::better);
        }
        List<CandidateStation> result = new ArrayList<>(bins.values());
        result.sort(Comparator.comparingDouble(CandidateStation::routeKm));
        return result;
    }

    private static CandidateStation better(CandidateStation a, CandidateStation b) {
        if (a.powerKw() != b.powerKw()) {
            return a.powerKw() > b.powerKw() ? a : b;
        }
        return a.detourKm() <= b.detourKm() ? a : b;
    }
}
