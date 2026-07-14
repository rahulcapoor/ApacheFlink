# =============================================================================
#  FedEx ETL - production image (parameterized per module).
#  Defaults build the Flink job; override BUILD_TASK/JAR to build the ingestion
#  service from the same context.
# =============================================================================

# ── Build stage ───────────────────────────────────────────────────────────────
FROM gradle:8.10-jdk21 AS build
WORKDIR /workspace
COPY . .
ARG BUILD_TASK=:apache-etl-job:shadowJar
RUN gradle --no-daemon clean ${BUILD_TASK}

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre AS runtime

# curl is used by the container HEALTHCHECK.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
ARG JAR=apache-etl-job/build/libs/apache-etl.jar
COPY --from=build /workspace/${JAR} /app/app.jar

# Non-root runtime user.
RUN useradd --system --uid 10001 fedex
USER fedex

# Defaults; override via environment / docker-compose .env.
ENV HEALTH_PORT=8081 \
    PROMETHEUS_PORT=9090 \
    JAVA_OPTS=""

EXPOSE 8081 9090

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD curl -fsS "http://localhost:${HEALTH_PORT}/health" || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
