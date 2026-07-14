# =============================================================================
#  FedEx Producer Service - production image.
# =============================================================================
FROM gradle:8.10-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon clean :apache-producer-service:bootJar

FROM eclipse-temurin:21-jre AS runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/apache-producer-service/build/libs/apache-producer-service.jar /app/app.jar
RUN useradd --system --uid 10002 producer
USER producer
ENV JAVA_OPTS=""
EXPOSE 8095
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
    CMD curl -fsS "http://localhost:8095/actuator/health" || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
