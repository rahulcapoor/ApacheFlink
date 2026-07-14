package com.fedex.etl.domain;

import java.io.Serializable;
import java.time.Instant;

/**
 * Immutable inbound shipment event as received from Azure Event Hub.
 *
 * <p>Fields map 1:1 to the source JSON. All fields are nullable at this stage;
 * validation happens downstream in the processing layer.
 */
public record ShipmentEvent(
        String eventId,
        String shipmentId,
        String trackingNumber,
        String origin,
        String destination,
        String status,
        Double weight,
        String serviceType,
        Instant eventTimestamp,
        String scanLocation) implements Serializable {

    private static final long serialVersionUID = 1L;
}
