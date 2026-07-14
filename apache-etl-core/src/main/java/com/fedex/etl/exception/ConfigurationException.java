package com.fedex.etl.exception;

/** Raised when required configuration is missing or cannot be parsed. */
public class ConfigurationException extends EtlException {

    private static final long serialVersionUID = 1L;

    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
