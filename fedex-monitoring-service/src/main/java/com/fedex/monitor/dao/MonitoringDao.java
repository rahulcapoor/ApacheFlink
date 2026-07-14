package com.fedex.monitor.dao;

import com.fedex.monitor.model.MonitorModels.DlqRow;
import com.fedex.monitor.model.MonitorModels.MetricsSnapshot;
import com.fedex.monitor.model.MonitorModels.ShipmentRecord;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** All read queries for the monitoring API (plus DLQ payload lookup for replay). */
@Repository
public class MonitoringDao {

    private final JdbcTemplate jdbc;

    public MonitoringDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Instant instant(ResultSet rs, String col) throws java.sql.SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toInstant();
    }

    private static final RowMapper<ShipmentRecord> SHIPMENT_MAPPER =
            (rs, i) ->
                    new ShipmentRecord(
                            rs.getString("event_id"),
                            rs.getString("shipment_id"),
                            rs.getString("tracking_number"),
                            rs.getString("origin"),
                            rs.getString("destination"),
                            rs.getString("status"),
                            (Double) rs.getObject("weight"),
                            rs.getString("service_type"),
                            instant(rs, "event_timestamp"),
                            instant(rs, "processed_timestamp"),
                            rs.getString("processing_version"));

    public List<ShipmentRecord> latestRecords(
            String shipmentId, String eventId, String trackingNumber, int limit) {
        StringBuilder sql =
                new StringBuilder(
                        "SELECT event_id, shipment_id, tracking_number, origin, destination, status, "
                                + "weight, service_type, event_timestamp, processed_timestamp, processing_version "
                                + "FROM shipment_events WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (shipmentId != null && !shipmentId.isBlank()) {
            sql.append(" AND shipment_id = ?");
            params.add(shipmentId);
        }
        if (eventId != null && !eventId.isBlank()) {
            sql.append(" AND event_id = ?");
            params.add(eventId);
        }
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            sql.append(" AND tracking_number = ?");
            params.add(trackingNumber);
        }
        sql.append(" ORDER BY processed_timestamp DESC NULLS LAST LIMIT ?");
        params.add(limit);
        return jdbc.query(sql.toString(), SHIPMENT_MAPPER, params.toArray());
    }

    private static final RowMapper<DlqRow> DLQ_MAPPER =
            (rs, i) ->
                    new DlqRow(
                            rs.getLong("id"),
                            rs.getString("event_id"),
                            rs.getString("shipment_id"),
                            rs.getString("failure_type"),
                            rs.getString("reason"),
                            rs.getString("payload"),
                            rs.getString("partition_id"),
                            instant(rs, "failed_time"),
                            rs.getInt("replay_count"),
                            instant(rs, "last_replayed"));

    public List<DlqRow> dlq(String failureType, int limit) {
        StringBuilder sql =
                new StringBuilder(
                        "SELECT id, event_id::text AS event_id, shipment_id, failure_type, reason, "
                                + "payload::text AS payload, partition_id, failed_time, replay_count, last_replayed "
                                + "FROM dlq_events WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (failureType != null && !failureType.isBlank()) {
            sql.append(" AND failure_type = ?");
            params.add(failureType);
        }
        sql.append(" ORDER BY failed_time DESC LIMIT ?");
        params.add(limit);
        return jdbc.query(sql.toString(), DLQ_MAPPER, params.toArray());
    }

    /** @return the raw JSON payload for a DLQ row, or null if not found. */
    public String dlqPayload(long id) {
        return jdbc.query(
                "SELECT payload::text AS payload FROM dlq_events WHERE id = ?",
                rs -> rs.next() ? rs.getString("payload") : null,
                id);
    }

    public void markReplayed(long id) {
        jdbc.update(
                "UPDATE dlq_events SET replay_count = replay_count + 1, last_replayed = now() WHERE id = ?",
                id);
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0L : n;
    }

    private double rate10s(String whereSql) {
        return count(whereSql) / 10.0;
    }

    public MetricsSnapshot metrics() {
        long producerSent = count("SELECT count(*) FROM producer_audit WHERE publish_status = 'SUCCESS'");
        long producerFailed = count("SELECT count(*) FROM producer_audit WHERE publish_status <> 'SUCCESS'");
        double producerRate =
                rate10s("SELECT count(*) FROM producer_audit WHERE published_time > now() - interval '10 seconds'");
        long inserted = count("SELECT count(*) FROM shipment_events");
        double sinkRate =
                rate10s("SELECT count(*) FROM shipment_events WHERE processed_timestamp > now() - interval '10 seconds'");
        double consumerRate =
                rate10s("SELECT count(*) FROM event_audit WHERE consumed_time > now() - interval '10 seconds'");
        long dlq = count("SELECT count(*) FROM dlq_events");
        Double avgLatency =
                jdbc.queryForObject(
                        "SELECT COALESCE(AVG(publish_latency_ms), 0) FROM producer_audit WHERE publish_status = 'SUCCESS'",
                        Double.class);
        return new MetricsSnapshot(
                producerSent,
                producerFailed,
                producerRate,
                inserted,
                sinkRate,
                consumerRate,
                dlq,
                avgLatency == null ? 0 : avgLatency,
                Instant.now());
    }
}
