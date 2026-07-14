package com.fedex.etl.domain;

import java.io.Serializable;
import java.time.Instant;

/**
 * Immutable shipment event after validation, normalization and enrichment.
 *
 * <p>Adds processing metadata ({@code processedTimestamp}, {@code processingVersion})
 * on top of the original {@link ShipmentEvent} payload. This is the shape that is
 * persisted to the sink layer.
 */
public record ProcessedShipmentEvent(
        String eventId,
        String shipmentId,
        String trackingNumber,
        String origin,
        String destination,
        String status,
        Double weight,
        String serviceType,
        Instant eventTimestamp,
        String scanLocation,
        Instant processedTimestamp,
        String processingVersion) implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Factory that copies the business fields from a {@link ShipmentEvent} and
     * attaches the supplied processing metadata.
     */
    public static ProcessedShipmentEvent from(
            ShipmentEvent event, Instant processedTimestamp, String processingVersion) {
        return new ProcessedShipmentEvent(
                event.eventId(),
                event.shipmentId(),
                event.trackingNumber(),
                event.origin(),
                event.destination(),
                event.status(),
                event.weight(),
                event.serviceType(),
                event.eventTimestamp(),
                event.scanLocation(),
                processedTimestamp,
                processingVersion);
    }
}
