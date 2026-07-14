package com.fedex.producer.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * Prometheus producer metrics (scraped at {@code /actuator/prometheus}). Rates
 * ({@code events_sent_per_second}, {@code bytes_sent_per_second}) are derived in
 * Prometheus via {@code rate(...)} over these counters.
 */
@Component
public class ProducerMetrics {

    private final Counter eventsSent;
    private final Counter eventsFailed;
    private final Timer publishLatency;
    private final DistributionSummary bytesSent;

    public ProducerMetrics(MeterRegistry registry) {
        this.eventsSent =
                Counter.builder("events_sent_total")
                        .description("Total events published to Event Hub")
                        .register(registry);
        this.eventsFailed =
                Counter.builder("events_failed_total")
                        .description("Total publish failures")
                        .register(registry);
        this.publishLatency =
                Timer.builder("publish_latency_ms")
                        .description("Publish latency to Event Hub")
                        .register(registry);
        this.bytesSent =
                DistributionSummary.builder("bytes_sent")
                        .baseUnit("bytes")
                        .description("Payload bytes published")
                        .register(registry);
    }

    public void recordSuccess(int payloadBytes, long latencyMs) {
        eventsSent.increment();
        bytesSent.record(payloadBytes);
        publishLatency.record(latencyMs, TimeUnit.MILLISECONDS);
    }

    public void recordFailure() {
        eventsFailed.increment();
    }
}
