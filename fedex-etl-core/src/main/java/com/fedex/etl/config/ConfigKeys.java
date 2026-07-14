package com.fedex.etl.config;

/** Central registry of configuration keys. The only permitted static utility class type (constants). */
public final class ConfigKeys {

    private ConfigKeys() {
        throw new AssertionError("No instances.");
    }

    // ── Azure Event Hub ──────────────────────────────────────────────────────
    public static final String EVENT_HUB_BOOTSTRAP_SERVERS = "EVENT_HUB_BOOTSTRAP_SERVERS";
    public static final String EVENT_HUB_CONNECTION_STRING = "EVENT_HUB_CONNECTION_STRING";
    public static final String EVENT_HUB_TOPIC = "EVENT_HUB_TOPIC";
    public static final String EVENT_HUB_CONSUMER_GROUP = "EVENT_HUB_CONSUMER_GROUP";

    // ── PostgreSQL ────────────────────────────────────────────────────────────
    public static final String POSTGRES_HOST = "POSTGRES_HOST";
    public static final String POSTGRES_PORT = "POSTGRES_PORT";
    public static final String POSTGRES_DB = "POSTGRES_DB";
    public static final String POSTGRES_USER = "POSTGRES_USER";
    public static final String POSTGRES_PASSWORD = "POSTGRES_PASSWORD";

    // ── Flink ─────────────────────────────────────────────────────────────────
    public static final String FLINK_PARALLELISM = "FLINK_PARALLELISM";
    public static final String FLINK_SINK_PARALLELISM = "FLINK_SINK_PARALLELISM";
    public static final String CHECKPOINT_INTERVAL = "CHECKPOINT_INTERVAL";
    public static final String ENABLE_KEYBY = "ENABLE_KEYBY";

    // ── Observability ─────────────────────────────────────────────────────────
    public static final String LOG_LEVEL = "LOG_LEVEL";
    public static final String PROMETHEUS_PORT = "PROMETHEUS_PORT";
    public static final String HEALTH_PORT = "HEALTH_PORT";

    // ── Ingestion service (independent producer project) ──────────────────────
    public static final String INGESTION_WORKERS = "INGESTION_WORKERS";
    public static final String INGESTION_TARGET_RPS = "INGESTION_TARGET_RPS";
    public static final String INGESTION_DURATION_SECONDS = "INGESTION_DURATION_SECONDS";
}
