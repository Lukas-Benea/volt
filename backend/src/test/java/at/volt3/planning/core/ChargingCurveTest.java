package at.volt3.planning.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChargingCurveTest {

    @Test
    void fullPowerBelowFiftyPercent() {
        // 10 % of 60 kWh = 6 kWh at 150 kW = 144 s
        assertEquals(144, ChargingCurve.seconds(20, 30, TestRoutes.CAR, 150, true), 1e-6);
    }

    @Test
    void lastTwentyPercentAreTheSlowest() {
        double middle = ChargingCurve.seconds(30, 50, TestRoutes.CAR, 150, true);
        double top = ChargingCurve.seconds(80, 100, TestRoutes.CAR, 150, true);
        assertTrue(top > 3 * middle);
    }

    @Test
    void stationAndCarLimitPower() {
        double slowStation = ChargingCurve.seconds(20, 40, TestRoutes.CAR, 50, true);
        double fastStation = ChargingCurve.seconds(20, 40, TestRoutes.CAR, 350, true);
        double carLimit = ChargingCurve.seconds(20, 40, TestRoutes.CAR, 150, true);
        assertEquals(3 * carLimit, slowStation, 1e-6);
        assertEquals(carLimit, fastStation, 1e-6);
    }

    @Test
    void acIsFlatAndLimitedByTheOnboardCharger() {
        double low = ChargingCurve.seconds(10, 20, TestRoutes.CAR, 22, false);
        double high = ChargingCurve.seconds(85, 95, TestRoutes.CAR, 22, false);
        assertEquals(low, high, 1e-6);
        assertEquals(6.0 / 11 * 3600, low, 1e-6);
    }

    @Test
    void nothingToChargeTakesNoTimeAndNoPowerTakesForever() {
        assertEquals(0, ChargingCurve.seconds(80, 80, TestRoutes.CAR, 150, true));
        VehicleSpec acOnly = new VehicleSpec(40, 15, 0, 7, 1400, java.util.EnumSet.of(Connector.TYPE2));
        assertEquals(Double.POSITIVE_INFINITY, ChargingCurve.seconds(20, 30, acOnly, 150, true));
    }
}
