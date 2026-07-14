package com.fedex.etl.config;

import com.fedex.etl.exception.ConfigurationException;

/**
 * Abstraction over a configuration source. Implementations resolve a raw string
 * value for a key. Typed accessors are provided as default methods so that no
 * static utility parsing class is required.
 *
 * <p>This is the seam that enables future Azure Key Vault support: swap the
 * implementation (see {@link KeyVaultConfigProvider}) without touching callers.
 */
public interface ConfigProvider {

    /**
     * @return the resolved value for {@code key}, or {@code null} if not present.
     */
    String get(String key);

    default String getOrDefault(String key, String defaultValue) {
        String value = get(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    default String getRequired(String key) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Missing required configuration: " + key);
        }
        return value;
    }

    default int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new ConfigurationException("Invalid integer for " + key + ": " + value, e);
        }
    }

    default long getLong(String key, long defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ConfigurationException("Invalid long for " + key + ": " + value, e);
        }
    }

    default boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }
}
