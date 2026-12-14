package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Cleans route elevation before it is used for energy.
 *
 * <p>Routing services take elevation from terrain models. Over tunnels and bridges that is the
 * terrain, not the road: a 6 km motorway tunnel can show up as a 700 m climb and descent. Two
 * steps make this much smaller without tunnel data:
 * <ol>
 *   <li>a moving average over {@value #WINDOW_KM} km removes sampling noise,</li>
 *   <li>a forward and a backward pass limit the gradient to {@value #MAX_GRADE} (roads with more
 *       than 10 % are rare on routes long enough to need charging).</li>
 * </ol>
 * Tunnels under high mountains are still overestimated a little; that keeps the plan on the safe side.
 */
public final class ElevationFilter {

    static final double WINDOW_KM = 1.0;
    static final double MAX_GRADE = 0.10;

    private ElevationFilter() {}

    public static List<RoutePoint> apply(List<RoutePoint> points) {
        int n = points.size();
        if (n < 3) {
            return points;
        }
        double[] km = new double[n];
        for (int i = 1; i < n; i++) {
            RoutePoint a = points.get(i - 1);
            RoutePoint b = points.get(i);
            km[i] = km[i - 1] + GeoMath.haversineKm(a.lat(), a.lon(), b.lat(), b.lon());
        }

        double[] smooth = new double[n];
        int lo = 0;
        int hi = 0;
        double sum = 0;
        for (int i = 0; i < n; i++) {
            while (hi < n && km[hi] <= km[i] + WINDOW_KM / 2) {
                sum += points.get(hi++).elevation();
            }
            while (km[lo] < km[i] - WINDOW_KM / 2) {
                sum -= points.get(lo++).elevation();
            }
            smooth[i] = sum / (hi - lo);
        }

        double[] forward = smooth.clone();
        for (int i = 1; i < n; i++) {
            double max = (km[i] - km[i - 1]) * 1000 * MAX_GRADE;
            forward[i] = clamp(forward[i], forward[i - 1] - max, forward[i - 1] + max);
        }
        double[] backward = smooth.clone();
        for (int i = n - 2; i >= 0; i--) {
            double max = (km[i + 1] - km[i]) * 1000 * MAX_GRADE;
            backward[i] = clamp(backward[i], backward[i + 1] - max, backward[i + 1] + max);
        }

        List<RoutePoint> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            // Both passes below the smoothed value: a spike up (tunnel), keep the lower envelope.
            // Both above: a dip (bridge over a valley), keep the upper one. Otherwise the road is real.
            double f = forward[i];
            double b = backward[i];
            double s = smooth[i];
            double e;
            if (f <= s && b <= s) {
                e = Math.min(f, b);
            } else if (f > s && b > s) {
                e = Math.max(f, b);
            } else {
                e = s;
            }
            RoutePoint p = points.get(i);
            result.add(new RoutePoint(p.lat(), p.lon(), e));
        }
        return result;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
