package at.volt3.api;

import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class PlaceResourceTest {

    @Test
    void onlyOneHomePlace() {
        String token = TestUsers.newToken();
        Map<String, Object> home = Map.of("kind", "HOME", "label", "Home", "address", "Linz", "lat", 48.3, "lon", 14.29);
        TestUsers.as(token).body(home).post("/api/v1/places").then().statusCode(201);
        TestUsers.as(token).body(home).post("/api/v1/places").then().statusCode(409)
                .body("code", equalTo("PLACE_KIND_TAKEN"));
    }

    @Test
    void recentSearchesKeepTheNewestTenWithoutDuplicates() {
        String token = TestUsers.newToken();
        for (int i = 0; i < 12; i++) {
            TestUsers.as(token).body(Map.of("label", "Place " + i, "lat", 48, "lon", 14))
                    .post("/api/v1/recent-searches").then().statusCode(200);
        }
        TestUsers.as(token).body(Map.of("label", "Place 5", "lat", 48, "lon", 14))
                .post("/api/v1/recent-searches").then().statusCode(200);

        TestUsers.as(token).get("/api/v1/recent-searches").then()
                .body("size()", equalTo(10))
                .body("[0].label", equalTo("Place 5"));
    }
}
