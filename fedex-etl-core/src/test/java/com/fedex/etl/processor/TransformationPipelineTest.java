package com.fedex.etl.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.exception.ValidationException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TransformationPipelineTest {

    private final TransformationPipeline pipeline =
            new TransformationPipeline(
                    new JsonValidator(),
                    new ShipmentTransformer(
                            "1.0.0",
                            Clock.fixed(Instant.parse("2026-07-10T08:30:05Z"), ZoneOffset.UTC)));

    @Test
    void processesValidEvent() {
        ShipmentEvent event =
                new ShipmentEvent(
                        "evt-1", "FDX1", "T1", "MEM", "DFW", "in_transit", 10.0, "GROUND",
                        Instant.parse("2026-07-10T08:30:00Z"), "MEM_HUB");

        ProcessedShipmentEvent processed = pipeline.process(event);

        assertEquals("IN_TRANSIT", processed.status());
    }

    @Test
    void throwsOnInvalidEvent() {
        ShipmentEvent invalid =
                new ShipmentEvent(
                        "evt", null, null, "MEM", "DFW", null, 1.0, "GROUND", null, "MEM_HUB");
        assertThrows(ValidationException.class, () -> pipeline.process(invalid));
    }
}
