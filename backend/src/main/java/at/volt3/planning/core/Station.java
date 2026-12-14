package at.volt3.planning.core;

import java.util.List;

/** A charging location as returned by the station source, independent of OpenChargeMap's format. */
public record Station(
        long id,
        String name,
        String operator,
        String address,
        double lat,
        double lon,
        List<Connection> connections,
        String usageCost) {

    public record Connection(Connector connector, double powerKw, int quantity) {}
}
