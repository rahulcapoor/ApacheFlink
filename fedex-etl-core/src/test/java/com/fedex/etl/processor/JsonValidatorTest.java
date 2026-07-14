package com.fedex.etl.processor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fedex.etl.domain.ShipmentEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JsonValidatorTest {

    private final JsonValidator validator = new JsonValidator();

    private static ShipmentEvent event(
            String shipmentId, String tracking, String status, Instant ts) {
        return new ShipmentEvent(
                "evt", shipmentId, tracking, "MEM", "DFW", status, 10.0, "GROUND", ts, "MEM_HUB");
    }

    @Test
    void acceptsValidEvent() {
        ValidationResult result =
                validator.validate(
                        event("FDX1", "T1", "IN_TRANSIT", Instant.parse("2026-07-10T08:30:00Z")));
        assertTrue(result.valid());
    }

    @Test
    void rejectsMissingShipmentId() {
        ValidationResult result =
                validator.validate(event(" ", "T1", "IN_TRANSIT", Instant.now()));
        assertFalse(result.valid());
        assertTrue(result.reason().contains("shipmentId"));
    }

    @Test
    void rejectsMissingTrackingNumber() {
        ValidationResult result = validator.validate(event("FDX1", null, "IN_TRANSIT", Instant.now()));
        assertFalse(result.valid());
        assertTrue(result.reason().contains("trackingNumber"));
    }

    @Test
    void rejectsMissingStatusAndTimestamp() {
        ValidationResult result = validator.validate(event("FDX1", "T1", null, null));
        assertFalse(result.valid());
        assertTrue(result.reason().contains("status"));
        assertTrue(result.reason().contains("eventTimestamp"));
    }

    @Test
    void rejectsNullEvent() {
        assertFalse(validator.validate(null).valid());
    }
}
