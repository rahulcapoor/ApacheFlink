package com.fedex.etl.config;

import static com.fedex.etl.config.ConfigKeys.HEALTH_PORT;
import static com.fedex.etl.config.ConfigKeys.LOG_LEVEL;
import static com.fedex.etl.config.ConfigKeys.PROMETHEUS_PORT;

import java.io.Serializable;

/** Immutable observability settings (metrics, health, logging). */
public record ObservabilityConfig(
        int prometheusPort,
        int healthPort,
        String logLevel) implements Serializable {

    private static final long serialVersionUID = 1L;

    public static ObservabilityConfig from(ConfigProvider provider) {
        return new ObservabilityConfig(
                provider.getInt(PROMETHEUS_PORT, 9090),
                provider.getInt(HEALTH_PORT, 8081),
                provider.getOrDefault(LOG_LEVEL, "INFO"));
    }
}
