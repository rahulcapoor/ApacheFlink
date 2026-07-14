package com.fedex.etl.source;

import com.fedex.etl.config.EventHubConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import org.apache.flink.api.connector.source.Source;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.kafka.common.TopicPartition;

/**
 * Reads shipment events from Azure Event Hub via its Kafka-compatible endpoint,
 * emitting {@link RawShipmentRecord}s that carry partition/offset metadata for
 * PostgreSQL checkpointing.
 *
 * <p>Starting offsets: if a resume map is supplied (loaded from the checkpoint
 * table) each partition resumes just past its last consumed offset; otherwise
 * consumption starts from the earliest records. When restoring from a Flink
 * savepoint, KafkaSource restores its own state and this initializer is ignored,
 * so the two mechanisms compose safely.
 *
 * <p>Authentication is SASL_SSL/PLAIN with the connection string as the password
 * (username is the literal {@code $ConnectionString}).
 */
public final class EventHubSourceConnector implements SourceConnector<RawShipmentRecord> {

    private static final String USERNAME = "$ConnectionString";

    private final EventHubConfig config;
    private final Map<Integer, Long> resumeOffsets;

    public EventHubSourceConnector(EventHubConfig config) {
        this(config, Map.of());
    }

    public EventHubSourceConnector(EventHubConfig config, Map<Integer, Long> resumeOffsets) {
        this.config = Objects.requireNonNull(config, "config");
        this.resumeOffsets = Map.copyOf(Objects.requireNonNull(resumeOffsets, "resumeOffsets"));
    }

    @Override
    public Source<RawShipmentRecord, ?, ?> createSource() {
        return KafkaSource.<RawShipmentRecord>builder()
                .setBootstrapServers(config.bootstrapServers())
                .setTopics(config.topic())
                .setGroupId(config.consumerGroup())
                .setStartingOffsets(startingOffsets())
                .setDeserializer(new RawShipmentDeserializationSchema())
                .setProperties(buildKafkaProperties())
                .build();
    }

    @Override
    public String name() {
        return "eventhub-source";
    }

    private OffsetsInitializer startingOffsets() {
        if (resumeOffsets.isEmpty()) {
            return OffsetsInitializer.earliest();
        }
        Map<TopicPartition, Long> offsets = new HashMap<>();
        // Stored value is the last CONSUMED offset; resume one past it.
        resumeOffsets.forEach(
                (partition, offset) ->
                        offsets.put(new TopicPartition(config.topic(), partition), offset + 1));
        return OffsetsInitializer.offsets(offsets);
    }

    private Properties buildKafkaProperties() {
        Properties props = new Properties();
        props.setProperty("security.protocol", "SASL_SSL");
        props.setProperty("sasl.mechanism", "PLAIN");
        props.setProperty(
                "sasl.jaas.config",
                "org.apache.kafka.common.security.plain.PlainLoginModule required "
                        + "username=\"" + USERNAME + "\" "
                        + "password=\"" + config.connectionString() + "\";");

        // Resilience: recover automatically from transient broker failures.
        props.setProperty("request.timeout.ms", "60000");
        props.setProperty("session.timeout.ms", "30000");
        props.setProperty("reconnect.backoff.ms", "1000");
        props.setProperty("reconnect.backoff.max.ms", "10000");
        props.setProperty("retry.backoff.ms", "1000");
        props.setProperty("metadata.max.age.ms", "180000");
        return props;
    }
}
