# FedEx ETL — Streaming Shipment ETL Platform

Production-grade streaming ETL built with **Java 21**, **Apache Flink 1.20**, **Gradle**, **PostgreSQL**, **Docker** and **Azure Event Hub**. It reads shipment events from Event Hub, validates and transforms them, optionally partitions by shipment, and writes the results to PostgreSQL — with Prometheus metrics, OpenTelemetry hooks, a health endpoint and a dead-letter stream.

---

## Architecture

```mermaid
flowchart LR
    EH[Azure Event Hub<br/>Kafka endpoint] --> SRC[EventHubSourceConnector<br/>KafkaSource]
    SRC --> DV[Deserialize + Validate<br/>ProcessFunction]
    DV -- invalid/malformed --> DLQ[(Dead-Letter Stream)]
    DV -- valid --> TR[Transform<br/>normalize + enrich + stamp]
    TR --> WM[Event-time Watermarks]
    WM --> ST{ENABLE_KEYBY?}
    ST -- true --> KB[keyBy shipmentId]
    ST -- false --> PT[pass-through]
    KB --> SINK[PostgresSinkConnector<br/>JDBC batch]
    PT --> SINK
    SINK --> PG[(PostgreSQL<br/>shipment_events)]
```

Hexagonal architecture: the **core** module holds domain, configuration, processing, metrics, telemetry and health with **no Flink dependency**; the **connectors** module holds Flink adapters (driven ports); the **job** module wires everything and is the deployable.

```
apache-etl/
├── settings.gradle · build.gradle · gradle.properties · .env.example
├── docker-compose.yml · Dockerfile · README.md
├── sql/postgres-init.sql          # shipment_events + flink_job_checkpoint
├── apache-etl-core/         # domain, config, processor, metrics, telemetry, health, checkpoint
├── apache-etl-connectors/   # EventHubSourceConnector, PostgresSinkConnector, PostgresCheckpointSink
├── apache-etl-job/          # FedExStreamingJob (main), strategy, Flink functions
└── apache-etl-ingestion/    # INDEPENDENT high-throughput producer (>= 2000 rec/s, >= 5 workers)
```

---

## Design principles

- Hexagonal architecture with driven-port interfaces (`SourceConnector`, `SinkConnector`, `ConfigProvider`, `ProcessingStrategy`, `TelemetryProvider`).
- Constructor injection; records for immutable data; SOLID throughout.
- **No hardcoded values** — all configuration flows through `ApplicationConfig`, sourced by a `ConfigProvider`.
- `System.getenv()` is only read inside `EnvConfigProvider`.
- Ready for **Azure Key Vault**: swap `EnvConfigProvider` for `KeyVaultConfigProvider` — no caller changes.
- Extensible sinks/sources: add ADX, SingleStore, Kafka, Data Lake by implementing the connector interfaces.

---

## Configuration

Resolution precedence (highest first): **environment variables → `application.properties` → code defaults**.

| Variable | Required | Default | Description |
|---|---|---|---|
| `EVENT_HUB_BOOTSTRAP_SERVERS` | ✅ | — | `namespace.servicebus.windows.net:9093` |
| `EVENT_HUB_CONNECTION_STRING` | ✅ | — | SAS connection string (used as SASL password) |
| `EVENT_HUB_TOPIC` | | `shipment-events` | Event Hub name / topic |
| `EVENT_HUB_CONSUMER_GROUP` | | `$Default` | Consumer group |
| `POSTGRES_HOST` | | `localhost` | DB host |
| `POSTGRES_PORT` | | `5432` | DB port |
| `POSTGRES_DB` | | `fedex_etl` | DB name |
| `POSTGRES_USER` | ✅ | — | DB user |
| `POSTGRES_PASSWORD` | ✅ | — | DB password |
| `FLINK_PARALLELISM` | | `5` | Source/pipeline parallelism (**floored at 5**) |
| `FLINK_SINK_PARALLELISM` | | `5` | PostgreSQL sink parallelism (**floored at 5**) |
| `CHECKPOINT_INTERVAL` | | `60000` | Flink checkpoint interval (ms) |
| `ENABLE_KEYBY` | | `false` | `true` → `keyBy(shipmentId)` |
| `LOG_LEVEL` | | `INFO` | Root/app log level |
| `PROMETHEUS_PORT` | | `9090` | Metrics scrape port (`/metrics`) |
| `HEALTH_PORT` | | `8081` | Health port (`/health`) |
| `INGESTION_WORKERS` | | `5` | Producer threads (**floored at 5**) |
| `INGESTION_TARGET_RPS` | | `2000` | Target records/sec into Event Hub |
| `INGESTION_DURATION_SECONDS` | | `60` | Ingestion run duration (0 = until stopped) |

Copy `.env.example` → `.env` and fill in the secrets.

---

## Build

```bash
# Fat (shadow) jars
./gradlew clean :apache-etl-job:shadowJar          # -> apache-etl-job/build/libs/apache-etl.jar
./gradlew clean :apache-etl-ingestion:shadowJar    # -> apache-etl-ingestion/build/libs/apache-etl-ingestion.jar

# Run tests
./gradlew test

# Run the ETL job locally (embedded Flink). Requires env vars / .env exported.
./gradlew :apache-etl-job:run

# Run the independent ingestion service (>= 2000 rec/s via >= 5 workers).
./gradlew :apache-etl-ingestion:run
```

> **Gradle wrapper:** if `./gradlew` is missing, generate it once with a local
> Gradle 8.x: `gradle wrapper --gradle-version 8.10`.

---

## Run with Docker Compose

```bash
cp .env.example .env          # then edit secrets
docker compose up -d --build  # postgres + etl-app (Flink embedded)

# Optional Flink cluster UI (JobManager on http://localhost:8082):
docker compose --profile cluster up -d
```

Publish test data (from a host with the jar/deps):

```bash
# Independent ingestion service (>= 2000 rec/s, >= 5 workers)
./gradlew :apache-etl-ingestion:run
# ...or as a container:
docker compose --profile ingestion up --build ingestion
```

Verify:

```bash
curl -s http://localhost:8081/health          # {"status":"UP", ...}
curl -s http://localhost:9090/metrics | grep records_   # Prometheus counters
docker exec -it apache-etl-postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -c "SELECT count(*) FROM shipment_events;"
```

---

## Metrics (Prometheus, `:9090/metrics`)

`records_received_total`, `records_processed_total`, `records_failed_total`,
`records_inserted_total`, `postgres_write_latency`, `eventhub_read_latency`,
`checkpoint_duration`, `keyby_partition_count`.

## Health (`:8081/health`)

Aggregates `application`, `flink` and `database` checks. Returns HTTP `200` when
all UP, `503` otherwise.

---

## Checkpointing & resume (PostgreSQL)

Beyond Flink's own checkpointing, the job persists the **highest consumed offset
per partition** to the `flink_job_checkpoint` table (`PostgresCheckpointSink`).
On a **cold restart** (no Flink savepoint), `FedExStreamingJob` reads that table
and resumes each Event Hub partition just past its last stored offset — so no data
is missed and many partitions/jobs are tracked independently via the composite
primary key `(job_name, topic, partition)`.

```sql
SELECT job_name, partition, last_offset, updated_at FROM flink_job_checkpoint;
```

With `FLINK_PARALLELISM` and `FLINK_SINK_PARALLELISM` floored at **5**, partitions
are consumed and written to PostgreSQL by at least five parallel subtasks for high
sink throughput.

---

## Linux deployment (Ubuntu 24.04)

**Install prerequisites**
```bash
sudo apt-get update
sudo apt-get install -y openjdk-21-jdk docker.io docker-compose-plugin
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER"   # re-login afterwards
```

**Deploy**
```bash
git clone <repo> && cd apache-etl
cp .env.example .env && $EDITOR .env
docker compose up -d --build
```

**Operate**
```bash
docker compose ps                     # status
docker compose logs -f etl-app        # logs
docker compose restart etl-app        # restart
docker compose down                   # stop (keeps data)
docker compose down -v                # stop + wipe DB volume
curl -s http://localhost:8081/health  # health verification
```

**Run without Docker**
```bash
./gradlew clean :apache-etl-job:shadowJar
export $(grep -v '^#' .env | xargs)   # load env
java -jar apache-etl-job/build/libs/apache-etl.jar
```

---

## Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| `Missing required configuration: EVENT_HUB_...` | env not set | populate `.env` / export vars |
| `database "fedex_etl" does not exist` | DB not initialized | recreate volume: `docker compose down -v && up -d` |
| Auth errors to Event Hub | bad connection string | verify `EVENT_HUB_CONNECTION_STRING` and `:9093` bootstrap |
| No rows in Postgres | no input / DLQ | check producer, `docker compose logs etl-app` for `[DLQ]` |
| Health `503` | database down | check `postgres` container health |
| Port already in use | 5432/8081/9090 taken | change ports in `.env` |

Logs never contain secrets — credentials are masked (`****`) before logging.

---

## Future enhancements

- **Azure Key Vault**: implement `KeyVaultConfigProvider.resolveSecret(...)`.
- **Additional sinks**: ADX, SingleStore, Kafka, Data Lake via `SinkConnector`.
- **Reference-data enrichment**: implement the enrichment hook in `ShipmentTransformer`.
- **Windowed aggregations** with allowed lateness + late side output.
- **OpenTelemetry export** to Azure Monitor (wire an OTLP exporter/agent).
- **Table partitioning** by `event_timestamp` for high-volume retention.
