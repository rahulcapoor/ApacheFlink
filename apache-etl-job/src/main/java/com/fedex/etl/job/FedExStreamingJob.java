package com.fedex.etl.job;

import com.fedex.etl.checkpoint.CheckpointStore;
import com.fedex.etl.checkpoint.PostgresCheckpointStore;
import com.fedex.etl.config.ApplicationConfig;
import com.fedex.etl.config.ConfigProvider;
import com.fedex.etl.config.EnvConfigProvider;
import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.health.DatabaseHealthCheck;
import com.fedex.etl.health.HealthCheck;
import com.fedex.etl.health.HealthCheckResult;
import com.fedex.etl.health.HealthServer;
import com.fedex.etl.health.SimpleHealthCheck;
import com.fedex.etl.metrics.EtlMetrics;
import com.fedex.etl.processor.ShipmentDeserializationValidationFunction;
import com.fedex.etl.processor.ShipmentTransformationFunction;
import com.fedex.etl.sink.DeadLetterLogSink;
import com.fedex.etl.sink.PostgresCheckpointSink;
import com.fedex.etl.sink.PostgresSinkConnector;
import com.fedex.etl.sink.SinkConnector;
import com.fedex.etl.source.EventHubSourceConnector;
import com.fedex.etl.source.RawShipmentRecord;
import com.fedex.etl.source.SourceConnector;
import com.fedex.etl.strategy.ProcessingStrategy;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.streaming.api.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.DataStreamSource;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.CheckpointConfig;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * FedEx streaming ETL job: Event Hub → validate/transform → strategy → PostgreSQL.
 *
 * <p>Dependencies are constructor-injected; {@link #main(String[])} performs the
 * composition-root wiring. Event-time semantics, checkpointing and dead-letter
 * routing are configured here.
 */
public final class FedExStreamingJob {

    private static final Logger LOG = LoggerFactory.getLogger(FedExStreamingJob.class);

    private static final String JOB_NAME = "FedEx Shipment ETL";
    private static final String PROCESSING_VERSION = "1.0.0";
    private static final Duration MAX_OUT_OF_ORDERNESS = Duration.ofSeconds(10);

    private final ApplicationConfig config;
    private final SourceConnector<RawShipmentRecord> source;
    private final SinkConnector<ProcessedShipmentEvent> sink;

    public FedExStreamingJob(
            ApplicationConfig config,
            SourceConnector<RawShipmentRecord> source,
            SinkConnector<ProcessedShipmentEvent> sink) {
        this.config = Objects.requireNonNull(config, "config");
        this.source = Objects.requireNonNull(source, "source");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public static void main(String[] args) throws Exception {
        ConfigProvider provider = new EnvConfigProvider();
        ApplicationConfig config = ApplicationConfig.load(provider);
        logStartup(config);

        EtlMetrics.startServer(config.observability().prometheusPort());
        startHealthEndpoint(config);

        // Resume from the durable PostgreSQL checkpoint (empty on first run).
        CheckpointStore checkpointStore = new PostgresCheckpointStore(config.postgres());
        Map<Integer, Long> resumeOffsets = loadResumeOffsets(checkpointStore, config);

        SourceConnector<RawShipmentRecord> source =
                new EventHubSourceConnector(config.eventHub(), resumeOffsets);
        SinkConnector<ProcessedShipmentEvent> sink = new PostgresSinkConnector(config.postgres());

        new FedExStreamingJob(config, source, sink).run();
    }

    /** Build and execute the Flink pipeline. */
    public void run() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        configureEnvironment(env);

        DataStreamSource<RawShipmentRecord> raw =
                env.fromSource(source.createSource(), WatermarkStrategy.noWatermarks(), source.name());
        raw.setParallelism(config.flink().parallelism());

        // Durable PostgreSQL checkpoint of consumed offsets (per partition), read
        // back on a cold restart to resume each partition.
        raw.addSink(new PostgresCheckpointSink(JOB_NAME, config.eventHub().topic(), config.postgres()))
                .name("checkpoint-sink")
                .uid("checkpoint-sink");

        SingleOutputStreamOperator<ShipmentEvent> validated =
                raw.process(new ShipmentDeserializationValidationFunction())
                        .name("deserialize-validate")
                        .uid("deserialize-validate");

        // Dead-letter side output: malformed / invalid records.
        validated
                .getSideOutput(ShipmentDeserializationValidationFunction.DEAD_LETTER)
                .addSink(new DeadLetterLogSink())
                .name("dead-letter-sink")
                .uid("dead-letter-sink");

        SingleOutputStreamOperator<ProcessedShipmentEvent> processed =
                validated
                        .map(new ShipmentTransformationFunction(PROCESSING_VERSION))
                        .name("transform")
                        .uid("transform");

        DataStream<ProcessedShipmentEvent> withWatermarks =
                processed.assignTimestampsAndWatermarks(watermarkStrategy());

        ProcessingStrategy strategy = ProcessingStrategy.of(config.flink().enableKeyBy());
        if (config.flink().enableKeyBy()) {
            EtlMetrics.KEYBY_PARTITION_COUNT.set(config.flink().parallelism());
        }
        LOG.info("Applying processing strategy: {}", strategy.name());
        DataStream<ProcessedShipmentEvent> partitioned = strategy.apply(withWatermarks);

        partitioned
                .addSink(sink.createSink())
                .name(sink.name())
                .uid(sink.name())
                .setParallelism(config.flink().sinkParallelism());

        LOG.info(
                "Submitting Flink job '{}' (parallelism={}, sinkParallelism={})",
                JOB_NAME,
                config.flink().parallelism(),
                config.flink().sinkParallelism());
        env.execute(JOB_NAME);
    }

    private void configureEnvironment(StreamExecutionEnvironment env) {
        env.setParallelism(config.flink().parallelism());
        env.enableCheckpointing(config.flink().checkpointIntervalMs());

        CheckpointConfig checkpoints = env.getCheckpointConfig();
        checkpoints.setCheckpointingMode(CheckpointingMode.EXACTLY_ONCE);
        checkpoints.setMinPauseBetweenCheckpoints(5_000L);
        checkpoints.setCheckpointTimeout(60_000L);
        checkpoints.setMaxConcurrentCheckpoints(1);
        checkpoints.setTolerableCheckpointFailureNumber(3);
    }

    private static WatermarkStrategy<ProcessedShipmentEvent> watermarkStrategy() {
        return WatermarkStrategy.<ProcessedShipmentEvent>forBoundedOutOfOrderness(MAX_OUT_OF_ORDERNESS)
                .withTimestampAssigner(
                        (event, recordTimestamp) ->
                                event.eventTimestamp() != null
                                        ? event.eventTimestamp().toEpochMilli()
                                        : recordTimestamp);
    }

    private static void startHealthEndpoint(ApplicationConfig config) throws IOException {
        List<HealthCheck> checks =
                List.of(
                        new SimpleHealthCheck("application", () -> HealthCheckResult.up("running")),
                        new SimpleHealthCheck("flink", () -> HealthCheckResult.up("job submitted")),
                        new DatabaseHealthCheck(config.postgres()));
        new HealthServer(config.observability().healthPort(), checks).start();
    }

    private static Map<Integer, Long> loadResumeOffsets(
            CheckpointStore checkpointStore, ApplicationConfig config) {
        try {
            return checkpointStore.loadOffsets(JOB_NAME, config.eventHub().topic());
        } catch (RuntimeException e) {
            LOG.warn("Could not load checkpoint offsets ({}); starting from earliest", e.getMessage());
            return Map.of();
        }
    }

    private static void logStartup(ApplicationConfig config) {
        LOG.info("Starting {} v{}", JOB_NAME, PROCESSING_VERSION);
        LOG.info(
                "Event Hub: servers={}, topic={}, consumerGroup={}, connectionString={}",
                config.eventHub().bootstrapServers(),
                config.eventHub().topic(),
                config.eventHub().consumerGroup(),
                mask(config.eventHub().connectionString()));
        LOG.info(
                "PostgreSQL: url={}, user={}, password={}",
                config.postgres().jdbcUrl(),
                config.postgres().user(),
                mask(config.postgres().password()));
        LOG.info(
                "Flink: parallelism={}, sinkParallelism={}, checkpointIntervalMs={}, enableKeyBy={}",
                config.flink().parallelism(),
                config.flink().sinkParallelism(),
                config.flink().checkpointIntervalMs(),
                config.flink().enableKeyBy());
        LOG.info(
                "Observability: prometheusPort={}, healthPort={}, logLevel={}",
                config.observability().prometheusPort(),
                config.observability().healthPort(),
                config.observability().logLevel());
    }

    /** Masks a secret so it is never written to logs. */
    private static String mask(String secret) {
        return (secret == null || secret.isEmpty()) ? "<empty>" : "****";
    }
}
