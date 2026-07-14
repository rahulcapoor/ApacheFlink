package com.fedex.etl.checkpoint;

import java.util.Map;

/**
 * Durable, queryable checkpoint of source progress. Stores the highest consumed
 * offset per (job, topic, partition) so a job can resume from where it stopped
 * after a cold restart (no Flink savepoint) by reading the backing table.
 *
 * <p>Abstracted so the storage technology (PostgreSQL today) can change without
 * affecting the pipeline.
 */
public interface CheckpointStore {

    /**
     * @return map of partition → last consumed offset for the given job/topic
     *     (empty if the job has never checkpointed).
     */
    Map<Integer, Long> loadOffsets(String jobName, String topic);

    /** Upsert the highest consumed offset for each partition (monotonic). */
    void saveOffsets(String jobName, String topic, Map<Integer, Long> offsets);
}
