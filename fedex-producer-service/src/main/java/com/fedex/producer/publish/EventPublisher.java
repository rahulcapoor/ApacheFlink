package com.fedex.producer.publish;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fedex.producer.audit.ProducerAuditDao;
import com.fedex.producer.generator.EventGenerator;
import com.fedex.producer.metrics.ProducerMetrics;
import com.fedex.producer.model.ShipmentEventPayload;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

/**
 * Publishes {@link ShipmentEventPayload}s to Azure Event Hub (Kafka endpoint),
 * capturing partition/latency, auditing every attempt and emitting metrics.
 */
@Service
public class EventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(EventPublisher.class);
    private static final long SEND_TIMEOUT_SECONDS = 30;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final ProducerAuditDao auditDao;
    private final ProducerMetrics metrics;
    private final EventGenerator generator;
    private final String topic;

    public EventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            ProducerAuditDao auditDao,
            ProducerMetrics metrics,
            EventGenerator generator,
            @Value("${app.eventhub.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.auditDao = auditDao;
        this.metrics = metrics;
        this.generator = generator;
        this.topic = topic;
    }

    /** Publish a single event; never throws — failures are audited and returned. */
    public PublishResult publish(ShipmentEventPayload payload) {
        long start = System.nanoTime();
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            long latencyMs = elapsedMs(start);
            audit(payload, "{}", null, "SERIALIZATION_ERROR", latencyMs);
            metrics.recordFailure();
            LOG.warn("Failed to serialize event {}", payload.eventId(), e);
            return PublishResult.failure(payload.eventId(), payload.shipmentId(), latencyMs);
        }

        try {
            SendResult<String, String> result =
                    kafkaTemplate
                            .send(topic, payload.shipmentId(), json)
                            .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long latencyMs = elapsedMs(start);
            int partition = result.getRecordMetadata().partition();
            audit(payload, json, String.valueOf(partition), "SUCCESS", latencyMs);
            metrics.recordSuccess(json.getBytes(StandardCharsets.UTF_8).length, latencyMs);
            return PublishResult.success(payload.eventId(), payload.shipmentId(), partition, latencyMs);
        } catch (Exception e) {
            long latencyMs = elapsedMs(start);
            audit(payload, json, null, "FAILED", latencyMs);
            metrics.recordFailure();
            LOG.warn("Failed to publish event {}", payload.eventId(), e);
            Thread.currentThread().interrupt();
            return PublishResult.failure(payload.eventId(), payload.shipmentId(), latencyMs);
        }
    }

    /** Generate and publish {@code count} random events. */
    public List<PublishResult> publishBatch(int count) {
        List<PublishResult> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(publish(generator.next()));
        }
        return results;
    }

    private void audit(
            ShipmentEventPayload payload, String json, String partition, String status, long latencyMs) {
        try {
            auditDao.record(
                    payload.eventId(),
                    payload.shipmentId(),
                    json,
                    partition,
                    status,
                    Instant.now(),
                    latencyMs);
        } catch (RuntimeException e) {
            LOG.error("Failed to write producer audit for {}", payload.eventId(), e);
        }
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
