package com.fedex.etl.exception;

/** Raised when a message cannot be deserialized into a domain object. */
public class DeserializationException extends EtlException {

    private static final long serialVersionUID = 1L;

    public DeserializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
