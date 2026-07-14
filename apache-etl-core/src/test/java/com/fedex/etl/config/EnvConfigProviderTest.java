package com.fedex.etl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fedex.etl.exception.ConfigurationException;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class EnvConfigProviderTest {

    private static EnvConfigProvider provider(Map<String, String> env, Map<String, String> props) {
        Properties properties = new Properties();
        props.forEach(properties::setProperty);
        return new EnvConfigProvider(env, properties);
    }

    @Test
    void environmentOverridesProperties() {
        EnvConfigProvider provider = provider(Map.of("KEY", "fromEnv"), Map.of("KEY", "fromProps"));
        assertEquals("fromEnv", provider.get("KEY"));
    }

    @Test
    void fallsBackToPropertiesWhenEnvAbsent() {
        EnvConfigProvider provider = provider(Map.of(), Map.of("KEY", "fromProps"));
        assertEquals("fromProps", provider.get("KEY"));
    }

    @Test
    void returnsNullWhenKeyAbsentEverywhere() {
        EnvConfigProvider provider = provider(Map.of(), Map.of());
        assertNull(provider.get("MISSING"));
    }

    @Test
    void blankEnvValueFallsBackToProperties() {
        EnvConfigProvider provider = provider(Map.of("KEY", "   "), Map.of("KEY", "fromProps"));
        assertEquals("fromProps", provider.get("KEY"));
    }

    @Test
    void typedAccessorsParseAndDefault() {
        EnvConfigProvider provider =
                provider(Map.of("INT", "42", "BOOL", "true"), Map.of());
        assertEquals(42, provider.getInt("INT", 1));
        assertEquals(7, provider.getInt("MISSING", 7));
        assertTrue(provider.getBoolean("BOOL", false));
        assertEquals("d", provider.getOrDefault("MISSING", "d"));
    }

    @Test
    void getRequiredThrowsWhenMissing() {
        EnvConfigProvider provider = provider(Map.of(), Map.of());
        assertThrows(ConfigurationException.class, () -> provider.getRequired("MISSING"));
    }

    @Test
    void getIntThrowsOnNonNumeric() {
        EnvConfigProvider provider = provider(Map.of("INT", "abc"), Map.of());
        assertThrows(ConfigurationException.class, () -> provider.getInt("INT", 0));
    }
}
