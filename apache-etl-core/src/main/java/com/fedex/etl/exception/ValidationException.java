package com.fedex.etl.exception;

/** Raised when a domain object fails business validation rules. */
public class ValidationException extends EtlException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
