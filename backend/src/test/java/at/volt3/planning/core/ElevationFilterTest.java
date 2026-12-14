package at.volt3.planning.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ElevationFilterTest {

    @Test
    void tunnelSpikeIsMostlyRemoved() {
        // 20 km at 500 m with a 2 km "tunnel" where the terrain model reads 1200 m
        RouteProfile raw = TestRoutes.withElevation(20, km -> km >= 9 && km <= 11 ? 1200 : 500, 20);

        assertTrue(raw.climbM() < 250, "climb was " + raw.climbM());
    }

    @Test
    void realRampsSurvive() {
        // A steady 5 % climb over 10 km is a real road and must stay
        RouteProfile ramp = TestRoutes.withElevation(10, km -> 200 + km * 50, 20);

        assertEquals(500, ramp.climbM(), 30);
    }
}
