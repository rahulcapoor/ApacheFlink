package com.fedex.etl.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProcessedShipmentEventTest {

    @Test
    void copiesBusinessFieldsAndStampsMetadata() {
        Instant eventTs = Instant.parse("2026-07-10T08:30:00Z");
        Instant processedTs = Instant.parse("2026-07-10T08:30:05Z");
        ShipmentEvent event =
                new ShipmentEvent(
                        "evt-1", "FDX1", "794857483848", "MEM", "DFW", "IN_TRANSIT", 15.5,
                        "PRIORITY_OVERNIGHT", eventTs, "MEM_HUB");

        ProcessedShipmentEvent processed =
                ProcessedShipmentEvent.from(event, processedTs, "1.0.0");

        assertEquals("evt-1", processed.eventId());
        assertEquals("FDX1", processed.shipmentId());
        assertEquals("794857483848", processed.trackingNumber());
        assertEquals(eventTs, processed.eventTimestamp());
        assertEquals(processedTs, processed.processedTimestamp());
        assertEquals("1.0.0", processed.processingVersion());
        assertEquals(15.5, processed.weight());
    }
}
