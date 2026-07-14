package com.fedex.producer.audit;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Persists every publish attempt (success or failure) to {@code producer_audit}. */
@Repository
public class ProducerAuditDao {

    private static final String INSERT_SQL =
            "INSERT INTO producer_audit "
                    + "(event_id, shipment_id, payload, partition_id, publish_status, published_time, publish_latency_ms) "
                    + "VALUES (?::uuid, ?, ?::jsonb, ?, ?, ?, ?)";

    private final JdbcTemplate jdbcTemplate;

    public ProducerAuditDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void record(
            String eventId,
            String shipmentId,
            String payloadJson,
            String partitionId,
            String status,
            Instant publishedTime,
            long latencyMs) {
        jdbcTemplate.update(
                INSERT_SQL,
                eventId,
                shipmentId,
                payloadJson,
                partitionId,
                status,
                Timestamp.from(publishedTime),
                latencyMs);
    }
}
