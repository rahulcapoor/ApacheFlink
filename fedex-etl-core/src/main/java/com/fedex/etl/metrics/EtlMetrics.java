package com.fedex.etl.metrics;

import io.prometheus.client.Counter;
import io.prometheus.client.Gauge;
import io.prometheus.client.Histogram;
import io.prometheus.client.exporter.HTTPServer;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central Prometheus metric registry for the ETL platform.
 *
 * <p>Metrics are held as static final fields so that Flink operators — which run
 * in distributed tasks and must not serialize non-serializable collectors — can
 * reference them safely from anywhere in the JVM. The scrape endpoint is started
 * once by the job's main method via {@link #startServer(int)}.
 */
public final class EtlMetrics {

    private static final Logger LOG = LoggerFactory.getLogger(EtlMetrics.class);

    public static final Counter RECORDS_RECEIVED = Counter.build()
            .name(MetricNames.RECORDS_RECEIVED)
            .help("Total raw records read from the source.")
            .register();

    public static final Counter RECORDS_PROCESSED = Counter.build()
            .name(MetricNames.RECORDS_PROCESSED)
            .help("Total records successfully validated and transformed.")
            .register();

    public static final Counter RECORDS_FAILED = Counter.build()
            .name(MetricNames.RECORDS_FAILED)
            .help("Total records that failed deserialization or validation (routed to DLQ).")
            .register();

    public static final Counter RECORDS_INSERTED = Counter.build()
            .name(MetricNames.RECORDS_INSERTED)
            .help("Total records written to the sink.")
            .register();

    public static final Histogram POSTGRES_WRITE_LATENCY = Histogram.build()
            .name(MetricNames.POSTGRES_WRITE_LATENCY)
            .help("PostgreSQL batch write latency in seconds.")
            .register();

    public static final Histogram EVENTHUB_READ_LATENCY = Histogram.build()
            .name(MetricNames.EVENTHUB_READ_LATENCY)
            .help("Event Hub read/deserialize latency in seconds.")
            .register();

    public static final Histogram CHECKPOINT_DURATION = Histogram.build()
            .name(MetricNames.CHECKPOINT_DURATION)
            .help("Checkpoint duration in seconds.")
            .register();

    public static final Gauge KEYBY_PARTITION_COUNT = Gauge.build()
            .name(MetricNames.KEYBY_PARTITION_COUNT)
            .help("Number of distinct keyBy partitions observed.")
            .register();

    private static HTTPServer server;

    private EtlMetrics() {
        throw new AssertionError("No instances.");
    }

    /** Start the Prometheus scrape endpoint (idempotent). */
    public static synchronized void startServer(int port) {
        if (server != null) {
            return;
        }
        try {
            server = new HTTPServer.Builder().withPort(port).build();
            LOG.info("Prometheus metrics endpoint started on :{}/metrics", port);
        } catch (IOException e) {
            LOG.error("Failed to start Prometheus metrics endpoint on :{}", port, e);
        }
    }

    /** Stop the scrape endpoint if running. */
    public static synchronized void stopServer() {
        if (server != null) {
            server.close();
            server = null;
            LOG.info("Prometheus metrics endpoint stopped");
        }
    }
}
