package at.volt3.planning.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PolylineTest {

    @Test
    void encodesTheReferenceExample() {
        // Example from the Google polyline documentation
        List<RoutePoint> points = List.of(
                new RoutePoint(38.5, -120.2, 0),
                new RoutePoint(40.7, -120.95, 0),
                new RoutePoint(43.252, -126.453, 0));
        assertEquals("_p~iF~ps|U_ulLnnqC_mqNvxq`@", Polyline.encode(points));
    }

    @Test
    void decodeIsTheInverseOfEncode() {
        List<RoutePoint> points = List.of(new RoutePoint(48.30639, 14.28611, 0), new RoutePoint(45.43713, 12.33265, 0));
        List<RoutePoint> decoded = Polyline.decode(Polyline.encode(points));
        assertEquals(points.get(1).lat(), decoded.get(1).lat(), 1e-5);
        assertEquals(points.get(1).lon(), decoded.get(1).lon(), 1e-5);
    }

    @Test
    void simplifyDropsPointsOnAStraightLine() {
        List<RoutePoint> simplified = Polyline.simplify(TestRoutes.flat(100).points(), 0.1);
        assertEquals(2, simplified.size());
    }
}
