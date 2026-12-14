package at.volt3.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class SupportResourceTest {

    @Inject
    MockMailbox mailbox;

    @ConfigProperty(name = "volt.support.mailbox")
    String supportMailbox;

    @BeforeEach
    void clear() {
        mailbox.clear();
    }

    @Test
    void ticketGetsANumberAndTwoMailsGoOut() {
        String reference = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Lukas", "email", "lukas@example.com", "category", "PLANNING",
                        "subject", "Stop missing", "message", "The planner skipped a charger near Graz."))
                .post("/api/v1/support/tickets")
                .then().statusCode(201)
                .body("reference", matchesPattern("VOLT-\\d{4}"))
                .body("status", equalTo("OPEN"))
                .extract().path("reference");

        assertEquals(1, mailbox.getMailsSentTo(supportMailbox).size());
        assertEquals(1, mailbox.getMailsSentTo("lukas@example.com").size());
        assertTrue(mailbox.getMailsSentTo("lukas@example.com").getFirst().getSubject().contains(reference));
    }

    @Test
    void ticketsOfALoggedInUserAreListed() {
        String token = TestUsers.newToken();
        TestUsers.as(token)
                .body(Map.of("name", "Lukas", "email", "lukas@example.com", "category", "BUG",
                        "subject", "Map is blank", "message", "On my phone the map stays grey."))
                .post("/api/v1/support/tickets").then().statusCode(201);
        TestUsers.as(token).get("/api/v1/support/tickets").then()
                .statusCode(200).body("size()", equalTo(1)).body("[0].subject", equalTo("Map is blank"));
    }

    @Test
    void shortMessagesAreRejected() {
        given().contentType(ContentType.JSON)
                .body(Map.of("name", "L", "email", "x@example.com", "category", "OTHER", "subject", "Hi", "message", "short"))
                .post("/api/v1/support/tickets")
                .then().statusCode(400)
                .body("fields.size()", equalTo(3));
    }
}
