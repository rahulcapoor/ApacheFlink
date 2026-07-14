package com.fedex.etl.processor;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.exception.ValidationException;
import java.io.Serializable;
import java.util.Objects;

/**
 * Orchestrates validation then transformation for a single event. Dependencies
 * are constructor-injected (SOLID / testability). Malformed or invalid records
 * cause a {@link ValidationException}, which the Flink layer converts into a
 * dead-letter record.
 */
public final class TransformationPipeline implements Serializable {

    private static final long serialVersionUID = 1L;

    private final JsonValidator validator;
    private final ShipmentTransformer transformer;

    public TransformationPipeline(JsonValidator validator, ShipmentTransformer transformer) {
        this.validator = Objects.requireNonNull(validator, "validator");
        this.transformer = Objects.requireNonNull(transformer, "transformer");
    }

    /**
     * Validate and transform an event.
     *
     * @throws ValidationException if the event fails validation.
     */
    public ProcessedShipmentEvent process(ShipmentEvent event) {
        ValidationResult result = validator.validate(event);
        if (!result.valid()) {
            throw new ValidationException(result.reason());
        }
        return transformer.transform(event);
    }
}
