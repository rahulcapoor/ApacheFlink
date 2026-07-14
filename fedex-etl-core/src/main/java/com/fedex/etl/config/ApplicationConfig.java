package com.fedex.etl.config;

import java.io.Serializable;
import java.util.Objects;

/**
 * Aggregate, immutable application configuration. This is the single object the
 * rest of the platform depends on; it is assembled once from a
 * {@link ConfigProvider} and passed via constructor injection.
 */
public record ApplicationConfig(
        EventHubConfig eventHub,
        PostgresConfig postgres,
        FlinkConfig flink,
        ObservabilityConfig observability) implements Serializable {

    private static final long serialVersionUID = 1L;

    public ApplicationConfig {
        Objects.requireNonNull(eventHub, "eventHub");
        Objects.requireNonNull(postgres, "postgres");
        Objects.requireNonNull(flink, "flink");
        Objects.requireNonNull(observability, "observability");
    }

    /** Assemble the full configuration tree from a provider. */
    public static ApplicationConfig load(ConfigProvider provider) {
        Objects.requireNonNull(provider, "provider");
        return new ApplicationConfig(
                EventHubConfig.from(provider),
                PostgresConfig.from(provider),
                FlinkConfig.from(provider),
                ObservabilityConfig.from(provider));
    }
}
