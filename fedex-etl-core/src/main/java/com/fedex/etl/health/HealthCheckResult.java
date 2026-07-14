package com.fedex.etl.health;

/** Result of a single {@link HealthCheck}. */
public record HealthCheckResult(HealthStatus status, String detail) {

    public static HealthCheckResult up(String detail) {
        return new HealthCheckResult(HealthStatus.UP, detail);
    }

    public static HealthCheckResult down(String detail) {
        return new HealthCheckResult(HealthStatus.DOWN, detail);
    }

    public boolean isUp() {
        return status == HealthStatus.UP;
    }
}
