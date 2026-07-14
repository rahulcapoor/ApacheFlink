package com.fedex.etl.processor;

import com.fedex.etl.domain.ShipmentEvent;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Applies the business validation rules for {@link ShipmentEvent}:
 * {@code shipmentId}, {@code trackingNumber}, {@code status} and
 * {@code eventTimestamp} are required. Invalid records are dropped and routed to
 * the dead-letter stream by the caller.
 */
public final class JsonValidator implements Serializable {

    private static final long serialVersionUID = 1L;

    public ValidationResult validate(ShipmentEvent event) {
        if (event == null) {
            return ValidationResult.invalid(List.of("event is null"));
        }
        List<String> errors = new ArrayList<>();
        requireText(errors, "shipmentId", event.shipmentId());
        requireText(errors, "trackingNumber", event.trackingNumber());
        requireText(errors, "status", event.status());
        if (event.eventTimestamp() == null) {
            errors.add("eventTimestamp is required");
        }
        return errors.isEmpty() ? ValidationResult.success() : ValidationResult.invalid(errors);
    }

    private static void requireText(List<String> errors, String field, String value) {
        if (value == null || value.isBlank()) {
            errors.add(field + " is required");
        }
    }
}
