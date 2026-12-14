package at.volt3.planning.core;

/** Small geometry helpers on a sphere; accurate enough for route-scale distances. */
public final class GeoMath {

    public static final double EARTH_RADIUS_KM = 6371.0088;

    private GeoMath() {}

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /**
     * Distance from point P to segment AB and the fraction t (0..1) of the closest point along AB.
     * Uses a local equirectangular projection around the segment, fine for segments of a few km.
     */
    public static double[] pointToSegment(double pLat, double pLon, double aLat, double aLon, double bLat, double bLon) {
        double kx = Math.cos(Math.toRadians((aLat + bLat) / 2)) * Math.toRadians(EARTH_RADIUS_KM);
        double ky = Math.toRadians(EARTH_RADIUS_KM);
        double ax = aLon * kx;
        double ay = aLat * ky;
        double bx = bLon * kx;
        double by = bLat * ky;
        double px = pLon * kx;
        double py = pLat * ky;
        double dx = bx - ax;
        double dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / len2));
        double cx = ax + t * dx - px;
        double cy = ay + t * dy - py;
        return new double[] {Math.sqrt(cx * cx + cy * cy), t};
    }
}
