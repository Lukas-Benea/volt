package at.volt3.planning.core;

/**
 * A station that fits the car and the filters, placed on the route.
 *
 * @param routeKm   position of the closest route point
 * @param detourKm  one-way road distance from the route to the station (estimate)
 * @param powerKw   usable power: the lower of the best compatible connection and the car's limit
 */
public record CandidateStation(Station station, double routeKm, double detourKm, Connector connector, double powerKw) {

    public boolean dc() {
        return connector.isDc();
    }
}
