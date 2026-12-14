package at.volt3.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

import at.volt3.integration.ocm.StationGateway;
import at.volt3.integration.openmeteo.WeatherGateway;
import at.volt3.integration.ors.RoutingGateway;
import at.volt3.planning.core.Connector;
import at.volt3.planning.core.GeoMath;
import at.volt3.planning.core.RoutePoint;
import at.volt3.planning.core.Station;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** External APIs are mocked: a straight 450 km road north with stations every 100 km. */
@QuarkusTest
class PlanAndTripResourceTest {

    static final double KM = 1 / (Math.toRadians(1) * GeoMath.EARTH_RADIUS_KM);

    @InjectMock
    RoutingGateway routing;

    @InjectMock
    StationGateway stations;

    @InjectMock
    WeatherGateway weather;

    @BeforeEach
    void stubs() {
        List<RoutePoint> road = new ArrayList<>();
        for (int i = 0; i <= 450; i++) {
            road.add(new RoutePoint(46 + i * KM, 14, 300));
        }
        when(routing.route(any(), anyBoolean())).thenReturn(new RoutingGateway.RouteResult(road, 450_000, 16_200));
        List<Station> list = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            list.add(new Station(i, "Charger " + i, "Op", "Road", 46 + i * 100 * KM, 14,
                    List.of(new Station.Connection(Connector.CCS2, 150, 4)), "0.59 EUR/kWh"));
        }
        when(stations.alongRoute(any(), anyDouble())).thenReturn(list);
        when(weather.temperatureAt(anyDouble(), anyDouble(), any())).thenReturn(OptionalDouble.of(20));
    }

    static Map<String, Object> planBody() {
        return Map.of(
                "origin", Map.of("label", "South", "lat", 46.0, "lon", 14.0),
                "destination", Map.of("label", "North", "lat", 46 + 450 * KM, "lon", 14.0),
                "startSocPct", 80);
    }

    @Test
    void planNeedsAVehicle() {
        TestUsers.as(TestUsers.newToken()).body(planBody()).post("/api/v1/plans")
                .then().statusCode(409).body("code", equalTo("NO_VEHICLE"));
    }

    @Test
    void planReturnsBothStrategiesWithStopsAndSummary() {
        String token = TestUsers.newToken();
        TestUsers.createVehicle(token, "Planner");

        TestUsers.as(token).body(planBody()).post("/api/v1/plans")
                .then().statusCode(200)
                .body("plans", hasSize(2))
                .body("plans[0].status", equalTo("OK"))
                .body("plans[0].stops.size()", greaterThan(0))
                .body("plans[0].summary.arrivalSocPct", greaterThan(14))
                .body("plans[0].summary.co2SavedKg", greaterThan(0f))
                .body("plans.findAll { it.recommended }", hasSize(1))
                .body("weather.source", equalTo("open-meteo"))
                .body("route.geometry", notNullValue())
                .body("stationsConsidered", equalTo(4));
    }

    @Test
    void tripCanBeSavedListedSharedExportedAndDeleted() {
        String token = TestUsers.newToken();
        TestUsers.createVehicle(token, "Tripper");

        String id = TestUsers.as(token)
                .body(Map.of("plan", planBody(), "strategy", "EARLIEST_ARRIVAL"))
                .post("/api/v1/trips")
                .then().statusCode(201)
                .body("title", equalTo("South to North"))
                .body("stops.size()", greaterThan(0))
                .extract().path("id");

        TestUsers.as(token).get("/api/v1/trips").then().statusCode(200)
                .body("total", equalTo(1)).body("items[0].id", equalTo(id));

        TestUsers.as(token).get("/api/v1/trips/stats").then().statusCode(200)
                .body("trips", equalTo(1))
                .body("distanceKm", greaterThan(400f))
                .body("chargingStops", greaterThan(0))
                .body("months", hasSize(1));

        String shareToken = TestUsers.as(token).post("/api/v1/trips/" + id + "/share")
                .then().statusCode(200).body("url", containsString("/s/")).extract().path("token");
        given().get("/api/v1/shared/" + shareToken).then().statusCode(200)
                .body("title", equalTo("South to North"))
                .body("id", nullValue());

        TestUsers.as(token).get("/api/v1/trips/" + id + "/export.gpx").then().statusCode(200)
                .header("Content-Disposition", containsString("south-to-north.gpx"))
                .body(containsString("<gpx"));

        TestUsers.as(token).delete("/api/v1/trips/" + id + "/share").then().statusCode(204);
        given().get("/api/v1/shared/" + shareToken).then().statusCode(404).body("code", equalTo("SHARE_NOT_FOUND"));

        String stranger = TestUsers.newToken();
        TestUsers.as(stranger).get("/api/v1/trips/" + id).then().statusCode(404);

        TestUsers.as(token).delete("/api/v1/trips/" + id).then().statusCode(204);
        TestUsers.as(token).get("/api/v1/trips").then().body("total", equalTo(0));
    }

    @Test
    void unreachableDestinationIsExplained() {
        when(stations.alongRoute(any(), anyDouble())).thenReturn(List.of());
        String token = TestUsers.newToken();
        TestUsers.createVehicle(token, "Short range");

        TestUsers.as(token).body(planBody()).post("/api/v1/plans")
                .then().statusCode(200)
                .body("plans[0].status", equalTo("UNREACHABLE"))
                .body("plans[0].strandedAtKm", greaterThan(100f));

        TestUsers.as(token).body(Map.of("plan", planBody(), "strategy", "FEWEST_STOPS"))
                .post("/api/v1/trips").then().statusCode(422).body("code", equalTo("PLAN_UNREACHABLE"));
    }
}
