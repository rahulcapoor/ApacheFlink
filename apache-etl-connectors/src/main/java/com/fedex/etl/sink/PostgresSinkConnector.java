package com.fedex.etl.sink;

import com.fedex.etl.config.PostgresConfig;
import com.fedex.etl.domain.ProcessedShipmentEvent;
import java.util.Objects;
import org.apache.flink.connector.jdbc.JdbcConnectionOptions;
import org.apache.flink.connector.jdbc.JdbcExecutionOptions;
import org.apache.flink.connector.jdbc.JdbcSink;
import org.apache.flink.streaming.api.functions.sink.SinkFunction;

/**
 * PostgreSQL sink backed by Flink's JDBC connector.
 *
 * <p>Provides batched inserts (size 100 / flush 5s / 3 retries), pooled JDBC
 * connections, prepared statements and at-least-once transactional flushing.
 * Batch behaviour is configurable via the package-private constructor.
 */
public final class PostgresSinkConnector implements SinkConnector<ProcessedShipmentEvent> {

    private static final int BATCH_SIZE = 100;
    private static final long FLUSH_INTERVAL_MS = 5_000L;
    private static final int MAX_RETRIES = 3;
    private static final String DRIVER = "org.postgresql.Driver";

    private static final String INSERT_SQL =
            "INSERT INTO shipment_events "
                    + "(event_id, shipment_id, tracking_number, origin, destination, status, weight, "
                    + "service_type, scan_location, event_timestamp, processed_timestamp, processing_version) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final PostgresConfig config;
    private final JdbcExecutionOptions executionOptions;

    public PostgresSinkConnector(PostgresConfig config) {
        this(config, defaultExecutionOptions());
    }

    PostgresSinkConnector(PostgresConfig config, JdbcExecutionOptions executionOptions) {
        this.config = Objects.requireNonNull(config, "config");
        this.executionOptions = Objects.requireNonNull(executionOptions, "executionOptions");
    }

    @Override
    public SinkFunction<ProcessedShipmentEvent> createSink() {
        return JdbcSink.sink(
                INSERT_SQL,
                new ShipmentJdbcStatementBuilder(),
                executionOptions,
                new JdbcConnectionOptions.JdbcConnectionOptionsBuilder()
                        .withUrl(config.jdbcUrl())
                        .withDriverName(DRIVER)
                        .withUsername(config.user())
                        .withPassword(config.password())
                        .build());
    }

    @Override
    public String name() {
        return "postgres-sink";
    }

    private static JdbcExecutionOptions defaultExecutionOptions() {
        return JdbcExecutionOptions.builder()
                .withBatchSize(BATCH_SIZE)
                .withBatchIntervalMs(FLUSH_INTERVAL_MS)
                .withMaxRetries(MAX_RETRIES)
                .build();
    }
}
