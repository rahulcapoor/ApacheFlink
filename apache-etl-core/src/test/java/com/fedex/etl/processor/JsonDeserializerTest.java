package com.fedex.etl.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.exception.DeserializationException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JsonDeserializerTest {

    private final JsonDeserializer deserializer = JsonDeserializer.create();

    @Test
    void parsesValidPayload() {
        String json =
                """
                {
                  "shipmentId":"FDX123456",
                  "trackingNumber":"794857483848",
                  "origin":"MEM",
                  "destination":"DFW",
                  "status":"IN_TRANSIT",
                  "weight":15.5,
                  "serviceType":"PRIORITY_OVERNIGHT",
                  "eventTimestamp":"2026-07-10T08:30:00Z",
                  "scanLocation":"MEM_HUB"
                }
                """;

        ShipmentEvent event = deserializer.deserialize(json);

        assertEquals("FDX123456", event.shipmentId());
        assertEquals("794857483848", event.trackingNumber());
        assertEquals("IN_TRANSIT", event.status());
        assertEquals(15.5, event.weight());
        assertEquals(Instant.parse("2026-07-10T08:30:00Z"), event.eventTimestamp());
    }

    @Test
    void ignoresUnknownFields() {
        String json = "{\"shipmentId\":\"X\",\"unexpected\":\"y\"}";
        ShipmentEvent event = deserializer.deserialize(json);
        assertEquals("X", event.shipmentId());
    }

    @Test
    void throwsOnMalformedJson() {
        assertThrows(DeserializationException.class, () -> deserializer.deserialize("{not-json"));
    }

    @Test
    void throwsOnEmptyPayload() {
        assertThrows(DeserializationException.class, () -> deserializer.deserialize("  "));
    }

    @Test
    void roundTripsThroughSerialize() {
        ShipmentEvent event =
                new ShipmentEvent(
                        "evt-1", "FDX1", "T1", "MEM", "DFW", "CREATED", 1.0, "GROUND",
                        Instant.parse("2026-07-10T08:30:00Z"), "MEM_HUB");
        ShipmentEvent again = deserializer.deserialize(deserializer.serialize(event));
        assertEquals(event, again);
    }
}
