-- =============================================================================
--  FedEx ETL - Operations & Observability schema.
--  Runs after postgres-init.sql. Provides producer auditing, full event
--  lifecycle tracing, and a dead-letter store for the dashboards.
-- =============================================================================

-- ── Producer audit: every publish attempt (success or failure) ───────────────
CREATE TABLE IF NOT EXISTS producer_audit
(
    id                 BIGSERIAL PRIMARY KEY,
    event_id           UUID,
    shipment_id        VARCHAR(100),
    payload            JSONB,
    partition_id       VARCHAR(50),
    publish_status     VARCHAR(50),
    published_time     TIMESTAMP,
    publish_latency_ms BIGINT
);

CREATE INDEX IF NOT EXISTS idx_producer_audit_event_id ON producer_audit (event_id);
CREATE INDEX IF NOT EXISTS idx_producer_audit_shipment_id ON producer_audit (shipment_id);
CREATE INDEX IF NOT EXISTS idx_producer_audit_published_time ON producer_audit (published_time DESC);

-- ── Event lifecycle audit: one row per event, updated at each stage ───────────
CREATE TABLE IF NOT EXISTS event_audit
(
    event_id              UUID PRIMARY KEY,
    shipment_id           VARCHAR(100),
    source_time           TIMESTAMP,
    consumed_time         TIMESTAMP,
    transformed_time      TIMESTAMP,
    inserted_time         TIMESTAMP,
    end_to_end_latency_ms BIGINT,
    status                VARCHAR(50)
);

CREATE INDEX IF NOT EXISTS idx_event_audit_shipment_id ON event_audit (shipment_id);
CREATE INDEX IF NOT EXISTS idx_event_audit_inserted_time ON event_audit (inserted_time DESC);

-- ── Dead-letter store: failed records for the DLQ dashboard + replay ──────────
CREATE TABLE IF NOT EXISTS dlq_events
(
    id             BIGSERIAL PRIMARY KEY,
    event_id       UUID,
    shipment_id    VARCHAR(100),
    failure_type   VARCHAR(50),   -- VALIDATION | TRANSFORMATION | DATABASE | SERIALIZATION | CHECKPOINT
    reason         TEXT,
    payload        JSONB,
    partition_id   VARCHAR(50),
    failed_time    TIMESTAMP NOT NULL DEFAULT now(),
    replay_count   INTEGER NOT NULL DEFAULT 0,
    last_replayed  TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_dlq_events_failure_type ON dlq_events (failure_type);
CREATE INDEX IF NOT EXISTS idx_dlq_events_failed_time ON dlq_events (failed_time DESC);
CREATE INDEX IF NOT EXISTS idx_dlq_events_event_id ON dlq_events (event_id);
