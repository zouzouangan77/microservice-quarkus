package com.scalecore.gateway;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class GatewayHttpTestProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
            "gateway.services.auth", "http://localhost:1",
            "quarkus.http.test-port", "0"
        );
    }
}
