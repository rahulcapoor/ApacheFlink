package com.fedex.etl.exception;

/**
 * Base type for all ETL runtime failures. Allows callers to catch the whole
 * platform's error surface with a single type when needed.
 */
public class EtlException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EtlException(String message) {
        super(message);
    }

    public EtlException(String message, Throwable cause) {
        super(message, cause);
    }
}
