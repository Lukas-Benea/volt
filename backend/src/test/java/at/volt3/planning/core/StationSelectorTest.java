package at.volt3.planning.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class StationSelectorTest {

    private final RouteProfile route = TestRoutes.flat(100);

    @Test
    void placesStationsOnTheRouteAndEstimatesTheDetour() {
        List<CandidateStation> result = TestRoutes.candidates(route,
                List.of(TestRoutes.station(1, 40, 2, 150, Connector.CCS2)));

        assertEquals(1, result.size());
        assertEquals(40, result.getFirst().routeKm(), 0.1);
        assertEquals(2 * StationSelector.ROAD_FACTOR, result.getFirst().detourKm(), 0.05);
    }

    @Test
    void dropsStationsOutsideTheCorridor() {
        assertEquals(0, TestRoutes.candidates(route, List.of(TestRoutes.station(1, 40, 8, 150, Connector.CCS2))).size());
    }

    @Test
    void usesTheFastestCompatibleConnection() {
        Station mixed = new Station(1, "Mixed", null, null, TestRoutes.START_LAT + 30 * TestRoutes.KM_IN_DEG,
                TestRoutes.START_LON, List.of(
                        new Station.Connection(Connector.TYPE2, 22, 2),
                        new Station.Connection(Connector.CCS2, 50, 1),
                        new Station.Connection(Connector.CHADEMO, 100, 1)), null);

        CandidateStation c = TestRoutes.candidates(route, List.of(mixed)).getFirst();

        assertEquals(Connector.CCS2, c.connector());
        assertEquals(50, c.powerKw());
    }

    @Test
    void appliesConnectorAndPowerFilters() {
        List<Station> stations = List.of(
                TestRoutes.station(1, 20, 0, 22, Connector.TYPE2),
                TestRoutes.station(2, 50, 0, 50, Connector.CCS2),
                TestRoutes.station(3, 80, 0, 150, Connector.CCS2));

        List<CandidateStation> onlyFast = StationSelector.select(route, stations, TestRoutes.CAR,
                EnumSet.noneOf(Connector.class), 100, 5);
        List<CandidateStation> onlyType2 = StationSelector.select(route, stations, TestRoutes.CAR,
                EnumSet.of(Connector.TYPE2), 0, 5);

        assertEquals(List.of(3L), onlyFast.stream().map(c -> c.station().id()).toList());
        assertEquals(List.of(1L), onlyType2.stream().map(c -> c.station().id()).toList());
    }

    @Test
    void keepsOneStationPerTwoKilometres() {
        List<CandidateStation> result = TestRoutes.candidates(route, List.of(
                TestRoutes.station(1, 50.2, 0, 50, Connector.CCS2),
                TestRoutes.station(2, 50.8, 0, 150, Connector.CCS2)));

        assertEquals(1, result.size());
        assertEquals(2, result.getFirst().station().id());
    }
}
