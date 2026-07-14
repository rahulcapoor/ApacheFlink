package com.fedex.etl.health;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class HealthServerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void resultHelpers() {
        assertTrue(HealthCheckResult.up("ok").isUp());
        assertFalse(HealthCheckResult.down("bad").isUp());
    }

    @Test
    void aggregatesUpWhenAllUp() {
        List<HealthCheck> checks =
                List.of(
                        new SimpleHealthCheck("application", () -> HealthCheckResult.up("running")),
                        new SimpleHealthCheck("flink", () -> HealthCheckResult.up("ok")));
        String json = HealthServer.render(mapper, checks);
        assertTrue(json.contains("\"status\":\"UP\""));
    }

    @Test
    void aggregatesDownWhenAnyDown() {
        List<HealthCheck> checks =
                List.of(
                        new SimpleHealthCheck("application", () -> HealthCheckResult.up("running")),
                        new SimpleHealthCheck("database", () -> HealthCheckResult.down("no conn")));
        String json = HealthServer.render(mapper, checks);
        assertTrue(json.contains("\"status\":\"DOWN\""));
    }

    @Test
    void simpleCheckCatchesExceptions() {
        SimpleHealthCheck check =
                new SimpleHealthCheck(
                        "boom",
                        () -> {
                            throw new IllegalStateException("kaboom");
                        });
        assertFalse(check.check().isUp());
    }
}
