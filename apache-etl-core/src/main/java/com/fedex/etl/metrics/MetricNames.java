package com.fedex.etl.metrics;

/** Prometheus metric names exposed by the platform. Constants only. */
public final class MetricNames {

    private MetricNames() {
        throw new AssertionError("No instances.");
    }

    public static final String RECORDS_RECEIVED = "records_received_total";
    public static final String RECORDS_PROCESSED = "records_processed_total";
    public static final String RECORDS_FAILED = "records_failed_total";
    public static final String RECORDS_INSERTED = "records_inserted_total";
    public static final String POSTGRES_WRITE_LATENCY = "postgres_write_latency";
    public static final String EVENTHUB_READ_LATENCY = "eventhub_read_latency";
    public static final String CHECKPOINT_DURATION = "checkpoint_duration";
    public static final String KEYBY_PARTITION_COUNT = "keyby_partition_count";
}
