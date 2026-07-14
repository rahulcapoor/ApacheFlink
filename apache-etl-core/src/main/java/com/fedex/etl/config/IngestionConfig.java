package com.fedex.etl.config;

import static com.fedex.etl.config.ConfigKeys.INGESTION_DURATION_SECONDS;
import static com.fedex.etl.config.ConfigKeys.INGESTION_TARGET_RPS;
import static com.fedex.etl.config.ConfigKeys.INGESTION_WORKERS;

import java.io.Serializable;

/**
 * Immutable settings for the independent ingestion service.
 *
 * <p>At least {@link #MIN_WORKERS} producer threads always run so the service
 * can sustain a high target rate (default 2000 records/sec) into Event Hub.
 */
public record IngestionConfig(
        int workers,
        int targetRecordsPerSecond,
        int durationSeconds) implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Minimum number of concurrent producer workers. */
    public static final int MIN_WORKERS = 5;
    private static final int DEFAULT_TARGET_RPS = 2_000;
    private static final int DEFAULT_DURATION_SECONDS = 60;

    public static IngestionConfig from(ConfigProvider provider) {
        int workers = Math.max(MIN_WORKERS, provider.getInt(INGESTION_WORKERS, MIN_WORKERS));
        int targetRps = Math.max(1, provider.getInt(INGESTION_TARGET_RPS, DEFAULT_TARGET_RPS));
        int duration = Math.max(0, provider.getInt(INGESTION_DURATION_SECONDS, DEFAULT_DURATION_SECONDS));
        return new IngestionConfig(workers, targetRps, duration);
    }

    /** Per-worker target rate (records/sec), at least 1. */
    public int recordsPerSecondPerWorker() {
        return Math.max(1, targetRecordsPerSecond / workers);
    }
}
