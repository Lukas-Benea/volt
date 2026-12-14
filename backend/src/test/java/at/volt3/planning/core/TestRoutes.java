package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Synthetic routes and stations for planner tests: a straight road heading north. */
final class TestRoutes {

    static final double START_LAT = 46.0;
    static final double START_LON = 14.0;
    /** One km of latitude in degrees for the haversine used by {@link GeoMath}. */
    static final double KM_IN_DEG = 1 / (Math.toRadians(1) * GeoMath.EARTH_RADIUS_KM);

    /** 60 kWh usable, 20 kWh/100 km: 300 km on a full battery, 3 km per percent. */
    static final VehicleSpec CAR = new VehicleSpec(60, 20, 150, 11, 1800, EnumSet.of(Connector.CCS2, Connector.TYPE2));

    private TestRoutes() {}

    static RouteProfile flat(double lengthKm) {
        return flat(lengthKm, 20);
    }

    static RouteProfile flat(double lengthKm, double temperature) {
        return withElevation(lengthKm, km -> 200.0, temperature);
    }

    static RouteProfile withElevation(double lengthKm, java.util.function.DoubleUnaryOperator elevation, double temperature) {
        List<RoutePoint> points = new ArrayList<>();
        int steps = (int) Math.ceil(lengthKm);
        for (int i = 0; i <= steps; i++) {
            double km = Math.min(lengthKm, i);
            points.add(new RoutePoint(START_LAT + km * KM_IN_DEG, START_LON, elevation.applyAsDouble(km)));
        }
        // 100 km/h average
        return new RouteProfile(points, lengthKm / 100.0 * 3600, CAR, temperature);
    }

    static Station station(long id, double km, double offsetKm, double powerKw, Connector connector) {
        double lonPerKm = KM_IN_DEG / Math.cos(Math.toRadians(START_LAT + km * KM_IN_DEG));
        return new Station(id, "Station " + id, "Operator", "Road " + id,
                START_LAT + km * KM_IN_DEG, START_LON + offsetKm * lonPerKm,
                List.of(new Station.Connection(connector, powerKw, 2)), null);
    }

    static List<CandidateStation> candidates(RouteProfile route, List<Station> stations) {
        return StationSelector.select(route, stations, CAR, EnumSet.noneOf(Connector.class), 0, 5);
    }

    static PlanParameters params(int startSoc) {
        return new PlanParameters(startSoc, 15, 80, 300, 50);
    }
}
