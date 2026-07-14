package com.fedex.etl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fedex.etl.exception.ConfigurationException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class ApplicationConfigTest {

    private static ConfigProvider provider(Map<String, String> env) {
        return new EnvConfigProvider(env, new Properties());
    }

    private static Map<String, String> minimalValidEnv() {
        Map<String, String> env = new HashMap<>();
        env.put(ConfigKeys.EVENT_HUB_BOOTSTRAP_SERVERS, "ns.servicebus.windows.net:9093");
        env.put(ConfigKeys.EVENT_HUB_CONNECTION_STRING, "Endpoint=sb://ns/;SharedAccessKey=abc");
        env.put(ConfigKeys.POSTGRES_USER, "fedex");
        env.put(ConfigKeys.POSTGRES_PASSWORD, "secret");
        return env;
    }

    @Test
    void loadsWithDefaultsWhenOptionalKeysAbsent() {
        ApplicationConfig config = ApplicationConfig.load(provider(minimalValidEnv()));

        assertEquals("shipment-events", config.eventHub().topic());
        assertEquals("$Default", config.eventHub().consumerGroup());
        assertEquals("localhost", config.postgres().host());
        assertEquals(5432, config.postgres().port());
        assertEquals(5, config.flink().parallelism());
        assertEquals(5, config.flink().sinkParallelism());
        assertEquals(60_000L, config.flink().checkpointIntervalMs());
        assertFalse(config.flink().enableKeyBy());
        assertEquals(9090, config.observability().prometheusPort());
        assertEquals(8081, config.observability().healthPort());
    }

    @Test
    void appliesOverrides() {
        Map<String, String> env = minimalValidEnv();
        env.put(ConfigKeys.FLINK_PARALLELISM, "8");
        env.put(ConfigKeys.FLINK_SINK_PARALLELISM, "10");
        env.put(ConfigKeys.ENABLE_KEYBY, "true");
        env.put(ConfigKeys.CHECKPOINT_INTERVAL, "30000");

        ApplicationConfig config = ApplicationConfig.load(provider(env));

        assertEquals(8, config.flink().parallelism());
        assertEquals(10, config.flink().sinkParallelism());
        assertTrue(config.flink().enableKeyBy());
        assertEquals(30_000L, config.flink().checkpointIntervalMs());
    }

    @Test
    void clampsParallelismToMinimumFive() {
        Map<String, String> env = minimalValidEnv();
        env.put(ConfigKeys.FLINK_PARALLELISM, "2");
        env.put(ConfigKeys.FLINK_SINK_PARALLELISM, "1");

        ApplicationConfig config = ApplicationConfig.load(provider(env));

        assertEquals(5, config.flink().parallelism());
        assertEquals(5, config.flink().sinkParallelism());
    }

    @Test
    void throwsWhenRequiredEventHubMissing() {
        Map<String, String> env = minimalValidEnv();
        env.remove(ConfigKeys.EVENT_HUB_CONNECTION_STRING);
        assertThrows(ConfigurationException.class, () -> ApplicationConfig.load(provider(env)));
    }

    @Test
    void throwsWhenRequiredPostgresCredentialsMissing() {
        Map<String, String> env = minimalValidEnv();
        env.remove(ConfigKeys.POSTGRES_PASSWORD);
        assertThrows(ConfigurationException.class, () -> ApplicationConfig.load(provider(env)));
    }
}
