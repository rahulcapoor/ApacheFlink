package com.fedex.etl.processor;

import java.io.Serializable;
import java.util.List;

/** Outcome of validating a domain object. Immutable and serializable. */
public record ValidationResult(boolean valid, List<String> errors) implements Serializable {

    private static final long serialVersionUID = 1L;

    public ValidationResult {
        errors = List.copyOf(errors);
    }

    public static ValidationResult success() {
        return new ValidationResult(true, List.of());
    }

    public static ValidationResult invalid(List<String> errors) {
        return new ValidationResult(false, errors);
    }

    /** @return human-readable, comma-separated reason string (for DLQ / logs). */
    public String reason() {
        return String.join("; ", errors);
    }
}
