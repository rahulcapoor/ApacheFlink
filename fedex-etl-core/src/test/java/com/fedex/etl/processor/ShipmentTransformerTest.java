package com.fedex.etl.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ShipmentTransformerTest {

    private static final Instant NOW = Instant.parse("2026-07-10T08:30:05Z");
    private final ShipmentTransformer transformer =
            new ShipmentTransformer("1.0.0", Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void trimsNormalizesAndStampsMetadata() {
        ShipmentEvent event =
                new ShipmentEvent(
                        "evt-1",
                        "  FDX1  ",
                        " 794857483848 ",
                        "mem",
                        "dfw",
                        "in_transit",
                        15.5,
                        "priority_overnight",
                        Instant.parse("2026-07-10T08:30:00Z"),
                        "mem_hub");

        ProcessedShipmentEvent processed = transformer.transform(event);

        assertEquals("evt-1", processed.eventId());
        assertEquals("FDX1", processed.shipmentId());
        assertEquals("794857483848", processed.trackingNumber());
        assertEquals("MEM", processed.origin());
        assertEquals("DFW", processed.destination());
        assertEquals("IN_TRANSIT", processed.status());
        assertEquals("PRIORITY_OVERNIGHT", processed.serviceType());
        assertEquals("MEM_HUB", processed.scanLocation());
        assertEquals(NOW, processed.processedTimestamp());
        assertEquals("1.0.0", processed.processingVersion());
    }

    @Test
    void toleratesNullOptionalFields() {
        ShipmentEvent event =
                new ShipmentEvent(
                        "evt-2", "FDX1", "T1", null, null, "CREATED", null, null,
                        Instant.parse("2026-07-10T08:30:00Z"), null);

        ProcessedShipmentEvent processed = transformer.transform(event);

        assertEquals("CREATED", processed.status());
        assertEquals(NOW, processed.processedTimestamp());
    }
}
