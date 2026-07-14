package com.fedex.etl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class IngestionConfigTest {

    private static ConfigProvider provider(Map<String, String> env) {
        return new EnvConfigProvider(env, new Properties());
    }

    @Test
    void defaultsEnforceMinimums() {
        IngestionConfig config = IngestionConfig.from(provider(Map.of()));
        assertEquals(5, config.workers());
        assertEquals(2_000, config.targetRecordsPerSecond());
        assertEquals(60, config.durationSeconds());
        assertEquals(400, config.recordsPerSecondPerWorker());
    }

    @Test
    void clampsWorkersToMinimumFive() {
        Map<String, String> env = new HashMap<>();
        env.put(ConfigKeys.INGESTION_WORKERS, "2");
        assertEquals(5, IngestionConfig.from(provider(env)).workers());
    }

    @Test
    void appliesOverrides() {
        Map<String, String> env = new HashMap<>();
        env.put(ConfigKeys.INGESTION_WORKERS, "10");
        env.put(ConfigKeys.INGESTION_TARGET_RPS, "5000");
        env.put(ConfigKeys.INGESTION_DURATION_SECONDS, "30");

        IngestionConfig config = IngestionConfig.from(provider(env));

        assertEquals(10, config.workers());
        assertEquals(5_000, config.targetRecordsPerSecond());
        assertEquals(30, config.durationSeconds());
        assertEquals(500, config.recordsPerSecondPerWorker());
    }
}
