package com.fedex.etl.source;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.flink.util.Collector;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

class RawShipmentDeserializationSchemaTest {

    private final RawShipmentDeserializationSchema schema = new RawShipmentDeserializationSchema();

    private static final class ListCollector implements Collector<RawShipmentRecord> {
        final List<RawShipmentRecord> items = new ArrayList<>();

        @Override
        public void collect(RawShipmentRecord record) {
            items.add(record);
        }

        @Override
        public void close() {
            // no-op
        }
    }

    @Test
    void extractsPayloadPartitionAndOffset() {
        ConsumerRecord<byte[], byte[]> record =
                new ConsumerRecord<>(
                        "shipment-events", 3, 42L, null, "hello".getBytes(StandardCharsets.UTF_8));
        ListCollector collector = new ListCollector();

        schema.deserialize(record, collector);

        assertEquals(1, collector.items.size());
        RawShipmentRecord out = collector.items.get(0);
        assertEquals("hello", out.payload());
        assertEquals(3, out.partition());
        assertEquals(42L, out.offset());
    }

    @Test
    void skipsTombstones() {
        ConsumerRecord<byte[], byte[]> record =
                new ConsumerRecord<>("shipment-events", 0, 1L, null, null);
        ListCollector collector = new ListCollector();

        schema.deserialize(record, collector);

        assertTrue(collector.items.isEmpty());
    }
}
