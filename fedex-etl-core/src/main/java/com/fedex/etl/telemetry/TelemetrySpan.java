package com.fedex.etl.telemetry;

/** A single tracing span. {@link #close()} ends the span and detaches context. */
public interface TelemetrySpan extends AutoCloseable {

    void setAttribute(String key, String value);

    void recordException(Throwable error);

    @Override
    void close();
}
