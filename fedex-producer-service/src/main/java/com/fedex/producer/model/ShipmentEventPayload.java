package com.fedex.producer.model;

import java.time.Instant;

/**
 * Shipment event payload published to Event Hub. Mirrors the ETL domain shape
 * and carries the {@code eventId} that is traced through the whole pipeline.
 */
public record ShipmentEventPayload(
        String eventId,
        String shipmentId,
        String trackingNumber,
        String origin,
        String destination,
        String status,
        Double weight,
        String serviceType,
        Instant eventTimestamp,
        String scanLocation) {

    /** Return a copy with the given eventId (used when a custom event omits it). */
    public ShipmentEventPayload withEventId(String id) {
        return new ShipmentEventPayload(
                id, shipmentId, trackingNumber, origin, destination, status, weight,
                serviceType, eventTimestamp, scanLocation);
    }
}
