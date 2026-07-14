package com.fedex.etl.processor;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import java.io.Serializable;
import java.time.Clock;
import java.util.Objects;

/**
 * Normalizes and enriches a validated {@link ShipmentEvent} into a
 * {@link ProcessedShipmentEvent}:
 *
 * <ul>
 *   <li>Trims all string fields.</li>
 *   <li>Normalizes {@code status} and codes to upper case.</li>
 *   <li>Stamps {@code processedTimestamp} (from an injected {@link Clock}).</li>
 *   <li>Stamps {@code processingVersion}.</li>
 *   <li>Provides an enrichment hook for future reference-data joins.</li>
 * </ul>
 */
public final class ShipmentTransformer implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String processingVersion;
    private final Clock clock;

    public ShipmentTransformer(String processingVersion, Clock clock) {
        this.processingVersion = Objects.requireNonNull(processingVersion, "processingVersion");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ProcessedShipmentEvent transform(ShipmentEvent event) {
        Objects.requireNonNull(event, "event");
        ShipmentEvent normalized = enrich(normalize(event));
        return ProcessedShipmentEvent.from(normalized, clock.instant(), processingVersion);
    }

    private ShipmentEvent normalize(ShipmentEvent e) {
        return new ShipmentEvent(
                e.eventId(),
                trim(e.shipmentId()),
                trim(e.trackingNumber()),
                upper(e.origin()),
                upper(e.destination()),
                upper(e.status()),
                e.weight(),
                upper(e.serviceType()),
                e.eventTimestamp(),
                upper(e.scanLocation()));
    }

    /**
     * Enrichment hook. Currently an identity transform; future reference-data
     * lookups (lane, hub metadata, SLA joins) plug in here without touching the
     * pipeline wiring.
     */
    private ShipmentEvent enrich(ShipmentEvent event) {
        return event;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String upper(String value) {
        return value == null ? null : value.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
