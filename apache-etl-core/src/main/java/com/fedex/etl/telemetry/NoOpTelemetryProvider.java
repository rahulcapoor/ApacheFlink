package com.fedex.etl.telemetry;

/**
 * No-op telemetry used in tests and when tracing is disabled. Keeps call sites
 * unconditional (no null checks) per the Null Object pattern.
 */
public final class NoOpTelemetryProvider implements TelemetryProvider {

    private static final TelemetrySpan NO_OP_SPAN = new TelemetrySpan() {
        @Override
        public void setAttribute(String key, String value) {
            // no-op
        }

        @Override
        public void recordException(Throwable error) {
            // no-op
        }

        @Override
        public void close() {
            // no-op
        }
    };

    @Override
    public TelemetrySpan startSpan(String name) {
        return NO_OP_SPAN;
    }
}
