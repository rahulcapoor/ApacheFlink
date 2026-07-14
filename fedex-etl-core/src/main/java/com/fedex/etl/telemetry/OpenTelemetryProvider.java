package com.fedex.etl.telemetry;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;

/**
 * OpenTelemetry-backed {@link TelemetryProvider}. Uses the globally registered
 * {@code OpenTelemetry} instance so exporters (OTLP, Azure Monitor) can be wired
 * via configuration/agent without code changes.
 */
public final class OpenTelemetryProvider implements TelemetryProvider {

    private final Tracer tracer;

    public OpenTelemetryProvider(String instrumentationScope) {
        this.tracer = GlobalOpenTelemetry.getTracer(instrumentationScope);
    }

    @Override
    public TelemetrySpan startSpan(String name) {
        Span span = tracer.spanBuilder(name).startSpan();
        return new OpenTelemetrySpan(span);
    }

    private static final class OpenTelemetrySpan implements TelemetrySpan {

        private final Span span;
        private final Scope scope;

        private OpenTelemetrySpan(Span span) {
            this.span = span;
            this.scope = span.makeCurrent();
        }

        @Override
        public void setAttribute(String key, String value) {
            span.setAttribute(key, value);
        }

        @Override
        public void recordException(Throwable error) {
            span.recordException(error);
            span.setStatus(StatusCode.ERROR);
        }

        @Override
        public void close() {
            scope.close();
            span.end();
        }
    }
}
