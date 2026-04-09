package com.scalecore.gateway;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

@QuarkusTest
@TestProfile(GatewayHttpTestProfile.class)
class GatewaySecurityIntegrationTest {

    @Test
    void publicTokenRouteShouldBypassJwtFilter() {
        given()
            .contentType("application/json")
            .body("{}")
        .when()
            .post("/gateway/auth/token")
        .then()
            .statusCode(is(502));
    }

    @Test
    void protectedRouteShouldRequireJwtToken() {
        given()
        .when()
            .get("/gateway/products")
        .then()
            .statusCode(is(401));
    }
}
