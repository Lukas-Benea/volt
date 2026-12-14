package at.volt3.api;

import static io.restassured.RestAssured.given;

import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.UUID;

/** Registers fresh users through the API, so every test starts from its own account. */
final class TestUsers {

    static final String PASSWORD = "correct horse battery";

    private TestUsers() {}

    static String uniqueEmail() {
        return "driver-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    static String register(String email) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("displayName", "Test Driver", "email", email, "password", PASSWORD))
                .post("/api/v1/auth/register")
                .then().statusCode(201)
                .extract().path("token");
    }

    static String newToken() {
        return register(uniqueEmail());
    }

    static RequestSpecification as(String token) {
        return given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token);
    }

    static Map<String, Object> vehicle(String model) {
        return Map.of(
                "make", "Testla",
                "model", model,
                "usableBatteryKwh", 60,
                "consumptionKwh100km", 20,
                "maxDcKw", 150,
                "maxAcKw", 11,
                "connectors", java.util.List.of("CCS2", "TYPE2"),
                "massKg", 1800,
                "lastSocPct", 80);
    }

    static String createVehicle(String token, String model) {
        return as(token).body(vehicle(model)).post("/api/v1/vehicles").then().statusCode(201).extract().path("id");
    }
}
