package com.fedex.monitor.dao;

import com.fedex.monitor.model.MonitorModels.TraceStage;
import com.fedex.monitor.model.MonitorModels.TraceView;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Builds the end-to-end trace for one event by joining producer_audit,
 * event_audit and shipment_events on eventId (or shipmentId).
 */
@Repository
public class TraceDao {

    private final JdbcTemplate jdbc;

    public TraceDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public TraceView trace(String query) {
        Map<String, Object> prod =
                first(
                        jdbc.queryForList(
                                "SELECT event_id::text AS event_id, shipment_id, published_time, "
                                        + "publish_latency_ms FROM producer_audit "
                                        + "WHERE event_id::text = ? OR shipment_id = ? "
                                        + "ORDER BY published_time DESC LIMIT 1",
                                query,
                                query));
        Map<String, Object> ship =
                first(
                        jdbc.queryForList(
                                "SELECT event_id, shipment_id, processed_timestamp FROM shipment_events "
                                        + "WHERE event_id = ? OR shipment_id = ? "
                                        + "ORDER BY processed_timestamp DESC LIMIT 1",
                                query,
                                query));
        Map<String, Object> aud =
                first(
                        jdbc.queryForList(
                                "SELECT source_time, consumed_time, transformed_time, inserted_time, "
                                        + "end_to_end_latency_ms, status FROM event_audit "
                                        + "WHERE event_id::text = ? OR shipment_id = ? LIMIT 1",
                                query,
                                query));

        boolean found = prod != null || ship != null || aud != null;
        String eventId = coalesce(str(prod, "event_id"), str(ship, "event_id"));
        String shipmentId = coalesce(str(prod, "shipment_id"), str(ship, "shipment_id"));

        Instant published = inst(prod, "published_time");
        Instant consumed = inst(aud, "consumed_time");
        Instant transformed = inst(aud, "transformed_time");
        Instant inserted = coalesce(inst(aud, "inserted_time"), inst(ship, "processed_timestamp"));
        Long producerLatency = lng(prod, "publish_latency_ms");
        Long e2e = lng(aud, "end_to_end_latency_ms");
        if (e2e == null && published != null && inserted != null) {
            e2e = Duration.between(published, inserted).toMillis();
        }
        String status = coalesce(str(aud, "status"), found ? "IN_PIPELINE" : "NOT_FOUND");

        List<TraceStage> stages = new ArrayList<>();
        if (published != null) stages.add(new TraceStage("Published", published));
        if (consumed != null) stages.add(new TraceStage("Consumed", consumed));
        if (transformed != null) stages.add(new TraceStage("Transformed", transformed));
        if (inserted != null) stages.add(new TraceStage("Inserted DB", inserted));

        return new TraceView(
                eventId, shipmentId, published, consumed, transformed, inserted,
                producerLatency, e2e, status, stages, found);
    }

    private static Map<String, Object> first(List<Map<String, Object>> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }

    private static String str(Map<String, Object> m, String key) {
        if (m == null) return null;
        Object v = m.get(key);
        return v == null ? null : v.toString();
    }

    private static Instant inst(Map<String, Object> m, String key) {
        if (m == null) return null;
        return m.get(key) instanceof Timestamp t ? t.toInstant() : null;
    }

    private static Long lng(Map<String, Object> m, String key) {
        if (m == null) return null;
        return m.get(key) instanceof Number n ? n.longValue() : null;
    }

    private static <T> T coalesce(T a, T b) {
        return a != null ? a : b;
    }
}
