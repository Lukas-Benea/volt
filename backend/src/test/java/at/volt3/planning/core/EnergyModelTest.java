package at.volt3.planning.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnergyModelTest {

    @Test
    void flatRoadUsesRatedConsumption() {
        assertEquals(20, EnergyModel.segmentKwh(100, 0, TestRoutes.CAR, 1.0), 1e-9);
    }

    @Test
    void climbingCostsMoreAndDescentRecoversPart() {
        double flat = EnergyModel.segmentKwh(10, 0, TestRoutes.CAR, 1.0);
        double up = EnergyModel.segmentKwh(10, 500, TestRoutes.CAR, 1.0);
        double down = EnergyModel.segmentKwh(10, -500, TestRoutes.CAR, 1.0);

        // 500 m * 1900 kg * 9.81 / 3.6e6 = 2.59 kWh potential energy
        assertEquals(flat + 2.588 / 0.9, up, 0.01);
        assertTrue(down < flat);
        assertTrue(down >= 0);
    }

    @Test
    void steepDescentNeverAddsEnergy() {
        assertEquals(0, EnergyModel.segmentKwh(1, -300, TestRoutes.CAR, 1.0));
    }

    @Test
    void temperatureFactor() {
        assertEquals(1.0, EnergyModel.temperatureFactor(20), 1e-9);
        assertEquals(1.18, EnergyModel.temperatureFactor(0), 1e-9);
        assertEquals(1.07, EnergyModel.temperatureFactor(35), 1e-9);
        assertEquals(1.5, EnergyModel.temperatureFactor(-40), 1e-9);
    }

    @Test
    void routeProfileAddsClimbing() {
        RouteProfile flat = TestRoutes.flat(100);
        RouteProfile hill = TestRoutes.withElevation(100, km -> km < 50 ? 200 + km * 20 : 1200 - (km - 50) * 20, 20);

        assertEquals(1000, hill.climbM(), 1);
        assertEquals(1000, hill.descentM(), 1);
        assertTrue(hill.totalKwh() > flat.totalKwh());
    }
}
