package com.fedex.etl.config;

import static com.fedex.etl.config.ConfigKeys.CHECKPOINT_INTERVAL;
import static com.fedex.etl.config.ConfigKeys.ENABLE_KEYBY;
import static com.fedex.etl.config.ConfigKeys.FLINK_PARALLELISM;
import static com.fedex.etl.config.ConfigKeys.FLINK_SINK_PARALLELISM;

import java.io.Serializable;

/**
 * Immutable Flink runtime settings.
 *
 * <p>To ingest and sink at high throughput (target ≥ 2000 records/sec across
 * Event Hub partitions), both the source/pipeline parallelism and the sink
 * parallelism are floored at {@link #MIN_PARALLELISM} — at least five parallel
 * subtasks always run.
 */
public record FlinkConfig(
        int parallelism,
        int sinkParallelism,
        long checkpointIntervalMs,
        boolean enableKeyBy) implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Minimum number of parallel subtasks enforced for source, pipeline and sink. */
    public static final int MIN_PARALLELISM = 5;

    public static FlinkConfig from(ConfigProvider provider) {
        int parallelism = Math.max(MIN_PARALLELISM, provider.getInt(FLINK_PARALLELISM, MIN_PARALLELISM));
        int sinkParallelism =
                Math.max(MIN_PARALLELISM, provider.getInt(FLINK_SINK_PARALLELISM, MIN_PARALLELISM));
        return new FlinkConfig(
                parallelism,
                sinkParallelism,
                provider.getLong(CHECKPOINT_INTERVAL, 60_000L),
                provider.getBoolean(ENABLE_KEYBY, false));
    }
}
