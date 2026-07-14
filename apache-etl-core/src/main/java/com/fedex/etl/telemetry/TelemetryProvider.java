package com.fedex.etl.telemetry;

/**
 * Vendor-neutral tracing abstraction. Enables OpenTelemetry today and future
 * Azure Monitor export without changing call sites.
 */
public interface TelemetryProvider {

    /** Start a span; callers should use try-with-resources on the returned span. */
    TelemetrySpan startSpan(String name);
}
