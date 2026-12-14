package at.volt3.planning.core;

import static at.volt3.planning.core.TestRoutes.CAR;
import static at.volt3.planning.core.TestRoutes.candidates;
import static at.volt3.planning.core.TestRoutes.flat;
import static at.volt3.planning.core.TestRoutes.params;
import static at.volt3.planning.core.TestRoutes.station;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ChargingPlannerTest {

    @Nested
    @DisplayName("Destination within range")
    class NoCharging {

        @Test
        void reachesWithoutStoppingAndReportsArrivalCharge() {
            RouteProfile route = flat(150);
            List<CandidateStation> stations = candidates(route, List.of(station(1, 75, 0, 150, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);

            assertEquals(PlanOutcome.Status.NO_CHARGING_NEEDED, plan.status());
            assertTrue(plan.stops().isEmpty());
            // 150 km = 30 kWh = 50 % of 60 kWh
            assertEquals(30, plan.arrivalSocPct(), 1);
        }

        @Test
        void justInsideTheReserveNeedsNoStop() {
            // 80 % start, 15 % reserve: 65 % = 39 kWh = 195 km
            PlanOutcome plan = ChargingPlanner.plan(flat(193), CAR, List.of(), params(80), Strategy.FEWEST_STOPS);

            assertEquals(PlanOutcome.Status.NO_CHARGING_NEEDED, plan.status());
            assertTrue(plan.arrivalSocPct() >= 15);
        }

        @Test
        void justBeyondTheReserveIsUnreachableWithoutStations() {
            PlanOutcome plan = ChargingPlanner.plan(flat(198), CAR, List.of(), params(80), Strategy.FEWEST_STOPS);

            assertEquals(PlanOutcome.Status.UNREACHABLE, plan.status());
        }
    }

    @Nested
    @DisplayName("No station in range")
    class Unreachable {

        @Test
        void reportsWhereTheCarRunsLowWhenNoStationIsReachable() {
            RouteProfile route = flat(600);
            List<CandidateStation> stations = candidates(route, List.of(station(1, 400, 0, 150, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);

            assertEquals(PlanOutcome.Status.UNREACHABLE, plan.status());
            assertNull(plan.lastReachable());
            assertEquals(195, plan.strandedAtKm(), 2);
        }

        @Test
        void namesTheLastReachableStationBeforeAGap() {
            RouteProfile route = flat(700);
            List<CandidateStation> stations = candidates(route, List.of(station(1, 100, 0, 150, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.FEWEST_STOPS);

            assertEquals(PlanOutcome.Status.UNREACHABLE, plan.status());
            assertEquals(1, plan.lastReachable().station().id());
            // from km 100 with 90 % down to 15 %: 75 % = 225 km
            assertEquals(325, plan.strandedAtKm(), 2);
        }

        @Test
        void filtersThatRemoveEveryStationLeaveNothingToPlanWith() {
            RouteProfile route = flat(400);
            List<CandidateStation> stations = candidates(route, List.of(
                    station(1, 150, 0, 50, Connector.CHADEMO),
                    station(2, 200, 0, 50, Connector.CHADEMO)));

            assertTrue(stations.isEmpty());
            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);
            assertEquals(PlanOutcome.Status.UNREACHABLE, plan.status());
        }
    }

    @Nested
    @DisplayName("Charging stops")
    class Stops {

        @Test
        void oneStopChargesOnlyWhatTheNextLegNeeds() {
            RouteProfile route = flat(300);
            List<CandidateStation> stations = candidates(route, List.of(station(1, 150, 0, 150, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);

            assertEquals(PlanOutcome.Status.OK, plan.status());
            assertEquals(1, plan.stops().size());
            PlannedStop stop = plan.stops().getFirst();
            assertEquals(30, stop.arriveSocPct(), 1);   // 80 - 50
            assertEquals(65, stop.departSocPct(), 1);   // 15 reserve + 50 for the last 150 km
            assertTrue(plan.arrivalSocPct() >= 15);
            assertTrue(stop.chargeSeconds() > 0);
        }

        @ParameterizedTest
        @EnumSource(Strategy.class)
        void longTripNeverDropsBelowTheReserve(Strategy strategy) {
            RouteProfile route = flat(900);
            List<Station> raw = new ArrayList<>();
            IntStream.rangeClosed(1, 17).forEach(i -> raw.add(station(i, i * 50, 0.5, i % 3 == 0 ? 300 : 75, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, candidates(route, raw), params(80), strategy);

            assertEquals(PlanOutcome.Status.OK, plan.status());
            assertTrue(plan.stops().size() >= 3, "900 km with 300 km range needs several stops");
            plan.stops().forEach(s -> {
                assertTrue(s.arriveSocPct() >= 15, "arrived below reserve at " + s.candidate().routeKm());
                assertTrue(s.departSocPct() <= PlanParameters.FEWEST_STOPS_MIN_TARGET);
                assertTrue(s.departSocPct() > s.arriveSocPct());
            });
            assertTrue(plan.arrivalSocPct() >= 15);
            for (int i = 1; i < plan.stops().size(); i++) {
                assertTrue(plan.stops().get(i).candidate().routeKm() > plan.stops().get(i - 1).candidate().routeKm());
            }
        }

        /*
         * Fewest stops may charge to 90 %, short stops stay within the user's 80 % target.
         * So fewest stops never needs more stops; which one arrives first depends on the stations.
         */
        @Test
        void fewestStopsNeverStopsMoreOftenAndShortStopsStayWithinTheTarget() {
            RouteProfile route = flat(900);
            List<Station> raw = new ArrayList<>();
            IntStream.rangeClosed(1, 35).forEach(i -> raw.add(station(i, i * 25, 0.2, 150, Connector.CCS2)));
            List<CandidateStation> stations = candidates(route, raw);

            PlanOutcome fewest = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.FEWEST_STOPS);
            PlanOutcome earliest = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);

            assertTrue(fewest.stops().size() <= earliest.stops().size());
            assertTrue(earliest.stops().stream().allMatch(s -> s.departSocPct() <= 80));
            assertTrue(fewest.stops().stream().anyMatch(s -> s.departSocPct() > 80));
        }

        @Test
        void prefersAFastChargerOverASlowOneAtTheSamePlace() {
            RouteProfile route = flat(300);
            List<CandidateStation> stations = candidates(route, List.of(
                    station(1, 140, 0, 50, Connector.CCS2),
                    station(2, 160, 0, 300, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(80), Strategy.EARLIEST_ARRIVAL);

            assertEquals(1, plan.stops().size());
            assertEquals(2, plan.stops().getFirst().candidate().station().id());
            // The car limits a 300 kW charger to its own 150 kW.
            assertEquals(150, plan.stops().getFirst().candidate().powerKw());
        }

        @Test
        void startBelowReserveStillReachesTheFirstStation() {
            RouteProfile route = flat(200);
            List<CandidateStation> stations = candidates(route, List.of(station(1, 15, 0, 150, Connector.CCS2)));

            PlanOutcome plan = ChargingPlanner.plan(route, CAR, stations, params(10), Strategy.EARLIEST_ARRIVAL);

            assertEquals(PlanOutcome.Status.OK, plan.status());
            assertTrue(plan.startBelowReserve());
            assertEquals(1, plan.stops().size());
        }

        @Test
        void coldWeatherAddsAStop() {
            List<Station> raw = List.of(station(1, 130, 0, 150, Connector.CCS2));
            RouteProfile mild = flat(190, 20);
            RouteProfile cold = flat(190, -5);

            PlanOutcome mildPlan = ChargingPlanner.plan(mild, CAR, candidates(mild, raw), params(80), Strategy.EARLIEST_ARRIVAL);
            PlanOutcome coldPlan = ChargingPlanner.plan(cold, CAR, candidates(cold, raw), params(80), Strategy.EARLIEST_ARRIVAL);

            assertEquals(0, mildPlan.stops().size());
            assertEquals(1, coldPlan.stops().size());
        }
    }
}
