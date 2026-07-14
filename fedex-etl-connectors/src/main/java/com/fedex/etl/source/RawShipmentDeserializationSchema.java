package com.fedex.etl.source;

import java.nio.charset.StandardCharsets;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.connector.kafka.source.reader.deserializer.KafkaRecordDeserializationSchema;
import org.apache.flink.util.Collector;
import org.apache.kafka.clients.consumer.ConsumerRecord;

/**
 * Deserializes Kafka/Event Hub records into {@link RawShipmentRecord}, preserving
 * the partition and offset so downstream operators can checkpoint progress to
 * PostgreSQL. Records with a null value (tombstones) are skipped.
 */
public final class RawShipmentDeserializationSchema
        implements KafkaRecordDeserializationSchema<RawShipmentRecord> {

    private static final long serialVersionUID = 1L;

    @Override
    public void deserialize(
            ConsumerRecord<byte[], byte[]> record, Collector<RawShipmentRecord> out) {
        if (record.value() == null) {
            return;
        }
        String payload = new String(record.value(), StandardCharsets.UTF_8);
        out.collect(new RawShipmentRecord(payload, record.partition(), record.offset()));
    }

    @Override
    public TypeInformation<RawShipmentRecord> getProducedType() {
        return TypeInformation.of(RawShipmentRecord.class);
    }
}
