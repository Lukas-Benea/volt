package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.List;

/** Google encoded polyline format (precision 5), plus Douglas-Peucker simplification. */
public final class Polyline {

    private Polyline() {}

    public static String encode(List<RoutePoint> points) {
        StringBuilder out = new StringBuilder();
        long prevLat = 0;
        long prevLon = 0;
        for (RoutePoint p : points) {
            long lat = Math.round(p.lat() * 1e5);
            long lon = Math.round(p.lon() * 1e5);
            encodeValue(lat - prevLat, out);
            encodeValue(lon - prevLon, out);
            prevLat = lat;
            prevLon = lon;
        }
        return out.toString();
    }

    public static List<RoutePoint> decode(String encoded) {
        List<RoutePoint> points = new ArrayList<>();
        int index = 0;
        long lat = 0;
        long lon = 0;
        while (index < encoded.length()) {
            long[] r = decodeValue(encoded, index);
            lat += r[0];
            index = (int) r[1];
            r = decodeValue(encoded, index);
            lon += r[0];
            index = (int) r[1];
            points.add(new RoutePoint(lat / 1e5, lon / 1e5, 0));
        }
        return points;
    }

    /** Keeps the shape within {@code toleranceKm}; first and last point always stay. */
    public static List<RoutePoint> simplify(List<RoutePoint> points, double toleranceKm) {
        if (points.size() < 3) {
            return List.copyOf(points);
        }
        boolean[] keep = new boolean[points.size()];
        keep[0] = true;
        keep[points.size() - 1] = true;
        ArrayList<int[]> stack = new ArrayList<>();
        stack.add(new int[] {0, points.size() - 1});
        while (!stack.isEmpty()) {
            int[] range = stack.removeLast();
            int first = range[0];
            int last = range[1];
            double maxDist = 0;
            int index = -1;
            RoutePoint a = points.get(first);
            RoutePoint b = points.get(last);
            for (int i = first + 1; i < last; i++) {
                RoutePoint p = points.get(i);
                double d = GeoMath.pointToSegment(p.lat(), p.lon(), a.lat(), a.lon(), b.lat(), b.lon())[0];
                if (d > maxDist) {
                    maxDist = d;
                    index = i;
                }
            }
            if (index >= 0 && maxDist > toleranceKm) {
                keep[index] = true;
                stack.add(new int[] {first, index});
                stack.add(new int[] {index, last});
            }
        }
        List<RoutePoint> result = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            if (keep[i]) {
                result.add(points.get(i));
            }
        }
        return result;
    }

    private static void encodeValue(long value, StringBuilder out) {
        long v = value < 0 ? ~(value << 1) : value << 1;
        while (v >= 0x20) {
            out.append((char) ((0x20 | (v & 0x1f)) + 63));
            v >>= 5;
        }
        out.append((char) (v + 63));
    }

    private static long[] decodeValue(String s, int index) {
        long result = 0;
        int shift = 0;
        int b;
        do {
            b = s.charAt(index++) - 63;
            result |= (long) (b & 0x1f) << shift;
            shift += 5;
        } while (b >= 0x20);
        long value = (result & 1) != 0 ? ~(result >> 1) : result >> 1;
        return new long[] {value, index};
    }
}
