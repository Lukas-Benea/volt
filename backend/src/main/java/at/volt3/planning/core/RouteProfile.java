package at.volt3.planning.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The route as cumulative distance and cumulative energy per point, so any stretch of road can be
 * priced in O(log n). Built once per plan for one vehicle and one temperature.
 */
public final class RouteProfile {

    private final List<RoutePoint> points;
    private final double[] cumKm;
    private final double[] cumKwh;
    private final double durationSeconds;
    private final double tempFactor;
    private final double climbM;
    private final double descentM;

    public RouteProfile(List<RoutePoint> rawPoints, double durationSeconds, VehicleSpec vehicle, double temperatureC) {
        if (rawPoints.size() < 2) {
            throw new IllegalArgumentException("A route needs at least two points");
        }
        List<RoutePoint> points = ElevationFilter.apply(rawPoints);
        this.points = List.copyOf(points);
        this.durationSeconds = durationSeconds;
        this.tempFactor = EnergyModel.temperatureFactor(temperatureC);
        this.cumKm = new double[points.size()];
        this.cumKwh = new double[points.size()];
        double climb = 0;
        double descent = 0;
        for (int i = 1; i < points.size(); i++) {
            RoutePoint a = points.get(i - 1);
            RoutePoint b = points.get(i);
            double d = GeoMath.haversineKm(a.lat(), a.lon(), b.lat(), b.lon());
            double dh = b.elevation() - a.elevation();
            if (dh > 0) {
                climb += dh;
            } else {
                descent -= dh;
            }
            cumKm[i] = cumKm[i - 1] + d;
            cumKwh[i] = cumKwh[i - 1] + EnergyModel.segmentKwh(d, dh, vehicle, tempFactor);
        }
        this.climbM = climb;
        this.descentM = descent;
    }

    public double lengthKm() {
        return cumKm[cumKm.length - 1];
    }

    public double durationSeconds() {
        return durationSeconds;
    }

    public double temperatureFactor() {
        return tempFactor;
    }

    public double climbM() {
        return climbM;
    }

    public double descentM() {
        return descentM;
    }

    public double totalKwh() {
        return cumKwh[cumKwh.length - 1];
    }

    /** Energy between two positions along the route, in kWh. */
    public double kwhBetween(double fromKm, double toKm) {
        return energyAt(toKm) - energyAt(fromKm);
    }

    /** Driving time between two positions, assuming the route's average speed. */
    public double secondsBetween(double fromKm, double toKm) {
        double length = lengthKm();
        return length == 0 ? 0 : durationSeconds * (toKm - fromKm) / length;
    }

    /** The farthest position reachable from {@code fromKm} with {@code kwh} of energy. */
    public double reachKm(double fromKm, double kwh) {
        double target = energyAt(fromKm) + kwh;
        if (target >= totalKwh()) {
            return lengthKm();
        }
        int i = upperIndex(cumKwh, target);
        double span = cumKwh[i] - cumKwh[i - 1];
        double t = span == 0 ? 0 : (target - cumKwh[i - 1]) / span;
        return cumKm[i - 1] + t * (cumKm[i] - cumKm[i - 1]);
    }

    /** Closest position on the route to a point, and how far off the route the point is. */
    public Projection project(double lat, double lon) {
        double best = Double.MAX_VALUE;
        double bestKm = 0;
        for (int i = 1; i < points.size(); i++) {
            RoutePoint a = points.get(i - 1);
            RoutePoint b = points.get(i);
            double[] r = GeoMath.pointToSegment(lat, lon, a.lat(), a.lon(), b.lat(), b.lon());
            if (r[0] < best) {
                best = r[0];
                bestKm = cumKm[i - 1] + r[1] * (cumKm[i] - cumKm[i - 1]);
            }
        }
        return new Projection(bestKm, best);
    }

    /** Elevation along the route, reduced to at most {@code maxSamples} evenly spaced samples. */
    public List<ElevationSample> elevationProfile(int maxSamples) {
        List<ElevationSample> samples = new ArrayList<>();
        int n = points.size();
        int step = Math.max(1, (int) Math.ceil(n / (double) maxSamples));
        for (int i = 0; i < n; i += step) {
            samples.add(new ElevationSample(round1(cumKm[i]), Math.round(points.get(i).elevation())));
        }
        if ((n - 1) % step != 0) {
            samples.add(new ElevationSample(round1(cumKm[n - 1]), Math.round(points.get(n - 1).elevation())));
        }
        return samples;
    }

    public List<RoutePoint> points() {
        return points;
    }

    /** Position of point {@code index} along the route, in km. */
    public double kmAt(int index) {
        return cumKm[index];
    }

    private double energyAt(double km) {
        if (km <= 0) {
            return 0;
        }
        if (km >= lengthKm()) {
            return totalKwh();
        }
        int i = upperIndex(cumKm, km);
        double span = cumKm[i] - cumKm[i - 1];
        double t = span == 0 ? 0 : (km - cumKm[i - 1]) / span;
        return cumKwh[i - 1] + t * (cumKwh[i] - cumKwh[i - 1]);
    }

    /** First index whose value is >= target (array is non-decreasing, target inside the range). */
    private static int upperIndex(double[] values, double target) {
        int lo = 1;
        int hi = values.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (values[mid] < target) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    public record Projection(double routeKm, double offRouteKm) {}

    public record ElevationSample(double km, long elevation) {}
}
