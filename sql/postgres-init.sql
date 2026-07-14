-- =============================================================================
--  FedEx ETL - PostgreSQL schema bootstrap.
--  Executed automatically by the postgres container on first start
--  (mounted into /docker-entrypoint-initdb.d).
-- =============================================================================

CREATE TABLE IF NOT EXISTS shipment_events
(
    id                  BIGSERIAL PRIMARY KEY,
    event_id            VARCHAR(36),
    shipment_id         VARCHAR(100),
    tracking_number     VARCHAR(100),
    origin              VARCHAR(50),
    destination         VARCHAR(50),
    status              VARCHAR(50),
    weight              NUMERIC,
    service_type        VARCHAR(100),
    scan_location       VARCHAR(100),
    event_timestamp     TIMESTAMP,
    processed_timestamp TIMESTAMP,
    processing_version  VARCHAR(20)
);

-- ── Indexes ──────────────────────────────────────────────────────────────────
-- Point lookups / joins by shipment and tracking number.
CREATE INDEX IF NOT EXISTS idx_shipment_events_event_id
    ON shipment_events (event_id);
CREATE INDEX IF NOT EXISTS idx_shipment_events_shipment_id
    ON shipment_events (shipment_id);
CREATE INDEX IF NOT EXISTS idx_shipment_events_tracking_number
    ON shipment_events (tracking_number);
-- Filtering by status (dashboards, exception handling).
CREATE INDEX IF NOT EXISTS idx_shipment_events_status
    ON shipment_events (status);
-- Time-range scans. BRIN is compact and ideal for append-only, time-ordered data.
CREATE INDEX IF NOT EXISTS idx_shipment_events_event_ts_brin
    ON shipment_events USING BRIN (event_timestamp);
-- Common composite access pattern: latest events per shipment.
CREATE INDEX IF NOT EXISTS idx_shipment_events_shipment_event_ts
    ON shipment_events (shipment_id, event_timestamp DESC);

-- =============================================================================
--  Durable source checkpoint (per job / topic / partition).
--  The ETL job upserts the highest consumed offset here; on a cold restart it
--  reads this table to resume each partition from where it stopped. Supports
--  many concurrent jobs/partitions via the composite primary key.
-- =============================================================================
CREATE TABLE IF NOT EXISTS flink_job_checkpoint
(
    job_name             VARCHAR(200) NOT NULL,
    topic                VARCHAR(200) NOT NULL,
    partition            INTEGER      NOT NULL,
    last_offset          BIGINT       NOT NULL,
    last_event_timestamp TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT now(),
    PRIMARY KEY (job_name, topic, partition)
);

CREATE INDEX IF NOT EXISTS idx_job_checkpoint_job
    ON flink_job_checkpoint (job_name, topic);

-- =============================================================================
--  QUERY OPTIMIZATION RECOMMENDATIONS
-- -----------------------------------------------------------------------------
--  1. Append-only workload: run ANALYZE (or enable autovacuum analyze) so the
--     planner keeps accurate stats for the growing table.
--  2. For very high volume, PARTITION BY RANGE (event_timestamp) monthly and
--     attach the BRIN index per partition; drop old partitions instead of DELETE.
--  3. Prefer batch inserts (the sink uses batch size 100) to amortize WAL and
--     index maintenance cost.
--  4. If you frequently query "current status per shipment", consider a
--     materialized view keyed by shipment_id refreshed on a schedule.
--  5. Keep weight as NUMERIC for exactness; if aggregation performance matters
--     more than exactness, DOUBLE PRECISION is faster.
--  6. Use covering indexes (INCLUDE) for hot read paths to enable index-only scans.
-- =============================================================================
