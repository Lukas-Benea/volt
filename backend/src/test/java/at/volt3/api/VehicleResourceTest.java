package at.volt3.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class VehicleResourceTest {

    @Test
    void catalogIsPublicAndSearchable() {
        given().get("/api/v1/vehicle-models").then().statusCode(200).body("size()", greaterThan(10));
        given().queryParam("q", "ioniq").get("/api/v1/vehicle-models")
                .then().statusCode(200).body("[0].model", equalTo("Ioniq 5"));
    }

    @Test
    void firstVehicleIsActiveAndRangeIsCalculated() {
        String token = TestUsers.newToken();
        TestUsers.as(token).body(TestUsers.vehicle("One")).post("/api/v1/vehicles")
                .then().statusCode(201)
                .body("active", equalTo(true))
                .body("ratedRangeKm", equalTo(300));
    }

    @Test
    void exactlyOneVehicleStaysActive() {
        String token = TestUsers.newToken();
        String first = TestUsers.createVehicle(token, "One");
        String second = TestUsers.createVehicle(token, "Two");

        TestUsers.as(token).get("/api/v1/vehicles").then()
                .body("findAll { it.active }", hasSize(1))
                .body("find { it.active }.id", equalTo(first));

        TestUsers.as(token).post("/api/v1/vehicles/" + second + "/activate").then().statusCode(200);
        TestUsers.as(token).get("/api/v1/vehicles").then()
                .body("findAll { it.active }", hasSize(1))
                .body("find { it.active }.id", equalTo(second));

        TestUsers.as(token).delete("/api/v1/vehicles/" + second).then().statusCode(204);
        TestUsers.as(token).get("/api/v1/vehicles").then()
                .body("size()", equalTo(1))
                .body("[0].active", equalTo(true));
    }

    @Test
    void updateValidatesAndOtherUsersCannotSeeTheVehicle() {
        String token = TestUsers.newToken();
        String id = TestUsers.createVehicle(token, "Mine");

        Map<String, Object> invalid = new HashMap<>(TestUsers.vehicle("Mine"));
        invalid.put("usableBatteryKwh", 2);
        invalid.put("connectors", java.util.List.of());
        TestUsers.as(token).body(invalid).put("/api/v1/vehicles/" + id)
                .then().statusCode(400)
                .body("fields.field", org.hamcrest.Matchers.hasItems("usableBatteryKwh", "connectors"));

        String stranger = TestUsers.newToken();
        TestUsers.as(stranger).get("/api/v1/vehicles").then().body("size()", equalTo(0));
        TestUsers.as(stranger).delete("/api/v1/vehicles/" + id).then().statusCode(404);
    }
}
