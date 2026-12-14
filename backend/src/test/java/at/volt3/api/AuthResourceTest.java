package at.volt3.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AuthResourceTest {

    @Test
    void registerReturnsATokenAndTheProfile() {
        String email = TestUsers.uniqueEmail();
        given().contentType(ContentType.JSON)
                .body(Map.of("displayName", "Lukas", "email", email.toUpperCase(), "password", TestUsers.PASSWORD))
                .post("/api/v1/auth/register")
                .then().statusCode(201)
                .body("token", notNullValue())
                .body("user.email", equalTo(email))
                .body("user.displayName", equalTo("Lukas"))
                .body("user.settings.defaultReservePct", equalTo(15));
    }

    @Test
    void registerRejectsADuplicateEmailOnTheEmailField() {
        String email = TestUsers.uniqueEmail();
        TestUsers.register(email);
        given().contentType(ContentType.JSON)
                .body(Map.of("displayName", "Other", "email", email, "password", TestUsers.PASSWORD))
                .post("/api/v1/auth/register")
                .then().statusCode(409)
                .body("code", equalTo("EMAIL_TAKEN"))
                .body("fields[0].field", equalTo("email"));
    }

    @Test
    void validationErrorsNameEachField() {
        given().contentType(ContentType.JSON)
                .body(Map.of("displayName", "", "email", "not-an-email", "password", "short"))
                .post("/api/v1/auth/register")
                .then().statusCode(400)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("fields.field", containsInAnyOrder("displayName", "displayName", "email", "password"));
    }

    @Test
    void loginWorksOnlyWithTheRightPassword() {
        String email = TestUsers.uniqueEmail();
        TestUsers.register(email);

        given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", TestUsers.PASSWORD))
                .post("/api/v1/auth/login")
                .then().statusCode(200).body("token", notNullValue());

        given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", "wrong password"))
                .post("/api/v1/auth/login")
                .then().statusCode(401).body("code", equalTo("INVALID_CREDENTIALS"));
    }

    @Test
    void protectedEndpointsNeedAToken() {
        given().get("/api/v1/me").then().statusCode(401).body("code", equalTo("UNAUTHORIZED"));
        given().header("Authorization", "Bearer not-a-jwt").get("/api/v1/me").then().statusCode(401);
    }

    @Test
    void profileSettingsAndPasswordCanBeChanged() {
        String token = TestUsers.newToken();

        TestUsers.as(token).body(Map.of("displayName", "New Name"))
                .patch("/api/v1/me").then().statusCode(200).body("displayName", equalTo("New Name"));

        TestUsers.as(token).body(Map.of("email", TestUsers.uniqueEmail()))
                .patch("/api/v1/me").then().statusCode(400).body("code", equalTo("WRONG_PASSWORD"));

        TestUsers.as(token).body(Map.of(
                        "unitSystem", "MI", "avoidHighways", true, "theme", "DARK",
                        "defaultReservePct", 20, "defaultChargeTargetPct", 85,
                        "priceHomeKwh", 0.28, "priceAcKwh", 0.45, "priceDcKwh", 0.59,
                        "currency", "EUR", "locale", "en"))
                .put("/api/v1/me/settings").then().statusCode(200)
                .body("unitSystem", equalTo("MI"))
                .body("defaultReservePct", equalTo(20));

        TestUsers.as(token).body(Map.of("currentPassword", "nope nope", "newPassword", "another long one"))
                .put("/api/v1/me/password").then().statusCode(400).body("fields[0].field", equalTo("currentPassword"));
        TestUsers.as(token).body(Map.of("currentPassword", TestUsers.PASSWORD, "newPassword", "another long one"))
                .put("/api/v1/me/password").then().statusCode(204);
    }

    @Test
    void accountCanBeDeleted() {
        String email = TestUsers.uniqueEmail();
        String token = TestUsers.register(email);
        TestUsers.as(token).body(Map.of("currentPassword", TestUsers.PASSWORD)).delete("/api/v1/me")
                .then().statusCode(204);
        given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", TestUsers.PASSWORD))
                .post("/api/v1/auth/login")
                .then().statusCode(401);
    }
}
