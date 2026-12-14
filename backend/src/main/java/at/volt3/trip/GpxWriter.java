package at.volt3.trip;

import at.volt3.planning.core.Polyline;
import at.volt3.planning.core.RoutePoint;
import java.util.Locale;

/** Writes a trip as GPX 1.1: start, charging stops and destination as waypoints, the route as a track. */
final class GpxWriter {

    private GpxWriter() {}

    static String write(Trip trip) {
        StringBuilder gpx = new StringBuilder(64 * 1024);
        gpx.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<gpx version=\"1.1\" creator=\"Volt3\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
                .append("  <metadata><name>").append(xml(trip.title)).append("</name><time>")
                .append(trip.createdAt).append("</time></metadata>\n");
        wpt(gpx, trip.originLat, trip.originLon, "Start: " + trip.originLabel, null, "Flag, Green");
        for (TripChargingStop s : trip.stops) {
            String desc = String.format(Locale.ROOT, "%s, %.0f kW. Arrive %d %%, charge to %d %%, about %d min.",
                    s.connector, s.powerKw.doubleValue(), s.arriveSocPct, s.departSocPct, Math.round(s.chargeS / 60.0));
            wpt(gpx, s.lat, s.lon, "Charge " + s.position + ": " + s.name, desc, "Gas Station");
        }
        wpt(gpx, trip.destinationLat, trip.destinationLon, "Destination: " + trip.destinationLabel, null, "Flag, Red");
        gpx.append("  <trk><name>").append(xml(trip.title)).append("</name><trkseg>\n");
        for (RoutePoint p : Polyline.decode(trip.geometry)) {
            gpx.append(String.format(Locale.ROOT, "    <trkpt lat=\"%.5f\" lon=\"%.5f\"/>%n", p.lat(), p.lon()));
        }
        gpx.append("  </trkseg></trk>\n</gpx>\n");
        return gpx.toString();
    }

    private static void wpt(StringBuilder gpx, double lat, double lon, String name, String desc, String sym) {
        gpx.append(String.format(Locale.ROOT, "  <wpt lat=\"%.6f\" lon=\"%.6f\"><name>", lat, lon))
                .append(xml(name)).append("</name>");
        if (desc != null) {
            gpx.append("<desc>").append(xml(desc)).append("</desc>");
        }
        gpx.append("<sym>").append(sym).append("</sym></wpt>\n");
    }

    private static String xml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
