package com.fedex.etl.health;

import com.fedex.etl.config.PostgresConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/** Verifies PostgreSQL connectivity by opening a short-lived validated connection. */
public final class DatabaseHealthCheck implements HealthCheck {

    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final PostgresConfig config;

    public DatabaseHealthCheck(PostgresConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String name() {
        return "database";
    }

    @Override
    public HealthCheckResult check() {
        try (Connection connection =
                DriverManager.getConnection(config.jdbcUrl(), config.user(), config.password())) {
            return connection.isValid(VALIDATION_TIMEOUT_SECONDS)
                    ? HealthCheckResult.up("connection valid")
                    : HealthCheckResult.down("connection not valid");
        } catch (SQLException e) {
            return HealthCheckResult.down(e.getMessage());
        }
    }
}
