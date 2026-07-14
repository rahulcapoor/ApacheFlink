package com.fedex.monitor.model;

import java.time.Instant;
import java.util.List;

/** DTOs returned by the monitoring API. Nested records keep the model in one place. */
public final class MonitorModels {

    private MonitorModels() {}

    public record ShipmentRecord(
            String eventId,
            String shipmentId,
            String trackingNumber,
            String origin,
            String destination,
            String status,
            Double weight,
            String serviceType,
            Instant eventTimestamp,
            Instant processedTimestamp,
            String processingVersion) {}

    public record DlqRow(
            long id,
            String eventId,
            String shipmentId,
            String failureType,
            String reason,
            String payload,
            String partitionId,
            Instant failedTime,
            int replayCount,
            Instant lastReplayed) {}

    public record MetricsSnapshot(
            long producerSentTotal,
            long producerFailedTotal,
            double producerRatePerSec,
            long insertedTotal,
            double sinkRatePerSec,
            double consumerRatePerSec,
            long dlqTotal,
            double avgPublishLatencyMs,
            Instant asOf) {}

    public record TraceStage(String name, Instant at) {}

    public record TraceView(
            String eventId,
            String shipmentId,
            Instant publishedAt,
            Instant consumedAt,
            Instant transformedAt,
            Instant insertedAt,
            Long producerLatencyMs,
            Long endToEndLatencyMs,
            String status,
            List<TraceStage> stages,
            boolean found) {}

    public record TopologyNode(String id, String label, long count, double ratePerSec) {}

    public record TopologyEdge(String from, String to, double throughputPerSec) {}

    public record TopologyView(List<TopologyNode> nodes, List<TopologyEdge> edges) {}

    public record FlinkStatus(
            boolean available, String jobName, String state, Integer parallelism, String detail) {}
}
