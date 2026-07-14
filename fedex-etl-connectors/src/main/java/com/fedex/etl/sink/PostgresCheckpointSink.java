package com.fedex.etl.sink;

import com.fedex.etl.checkpoint.CheckpointStore;
import com.fedex.etl.checkpoint.PostgresCheckpointStore;
import com.fedex.etl.config.PostgresConfig;
import com.fedex.etl.source.RawShipmentRecord;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Persists source progress to PostgreSQL. Each parallel subtask owns a disjoint
 * set of partitions, tracks the highest offset seen per partition, and flushes
 * to the {@link CheckpointStore} every {@link #FLUSH_EVERY} records and on close.
 *
 * <p>Provides at-least-once resume semantics: after a cold restart the job reads
 * these offsets and resumes each partition just past the last flushed offset.
 * Helpers are created lazily so the function stays serializable.
 */
public final class PostgresCheckpointSink extends RichSinkFunction<RawShipmentRecord> {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(PostgresCheckpointSink.class);
    private static final int FLUSH_EVERY = 500;

    private final String jobName;
    private final String topic;
    private final PostgresConfig config;

    private transient CheckpointStore store;
    private transient Map<Integer, Long> maxOffsets;
    private transient int sinceFlush;

    public PostgresCheckpointSink(String jobName, String topic, PostgresConfig config) {
        this.jobName = Objects.requireNonNull(jobName, "jobName");
        this.topic = Objects.requireNonNull(topic, "topic");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public void invoke(RawShipmentRecord record, Context context) {
        ensureInitialized();
        maxOffsets.merge(record.partition(), record.offset(), Math::max);
        if (++sinceFlush >= FLUSH_EVERY) {
            flush();
        }
    }

    @Override
    public void close() {
        flush();
    }

    private void ensureInitialized() {
        if (store == null) {
            store = new PostgresCheckpointStore(config);
            maxOffsets = new HashMap<>();
            sinceFlush = 0;
        }
    }

    private void flush() {
        if (maxOffsets != null && !maxOffsets.isEmpty()) {
            store.saveOffsets(jobName, topic, maxOffsets);
            LOG.debug("Flushed {} partition checkpoints for job '{}'", maxOffsets.size(), jobName);
            sinceFlush = 0;
        }
    }
}
