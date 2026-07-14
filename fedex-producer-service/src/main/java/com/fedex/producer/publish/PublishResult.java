package com.fedex.producer.publish;

/** Outcome of a single publish attempt (returned to the Producer UI). */
public record PublishResult(
        String eventId, String shipmentId, int partition, String status, long latencyMs) {

    public static PublishResult success(String eventId, String shipmentId, int partition, long latencyMs) {
        return new PublishResult(eventId, shipmentId, partition, "SUCCESS", latencyMs);
    }

    public static PublishResult failure(String eventId, String shipmentId, long latencyMs) {
        return new PublishResult(eventId, shipmentId, -1, "FAILED", latencyMs);
    }
}
