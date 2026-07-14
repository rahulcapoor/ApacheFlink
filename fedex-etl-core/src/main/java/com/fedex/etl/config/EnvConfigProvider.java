package com.fedex.etl.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default {@link ConfigProvider}. Resolution precedence (highest first):
 *
 * <ol>
 *   <li>Environment variables</li>
 *   <li>{@code application.properties} on the classpath</li>
 *   <li>Caller-supplied defaults (via the typed accessors on {@link ConfigProvider})</li>
 * </ol>
 *
 * <p>This is the single place in the codebase that is allowed to read
 * {@link System#getenv()}; every other component depends on {@link ConfigProvider}.
 */
public final class EnvConfigProvider implements ConfigProvider {

    private static final Logger LOG = LoggerFactory.getLogger(EnvConfigProvider.class);
    private static final String PROPERTIES_RESOURCE = "application.properties";

    private final Map<String, String> environment;
    private final Properties properties;

    /** Production constructor: real environment + classpath properties. */
    public EnvConfigProvider() {
        this(System.getenv(), loadProperties());
    }

    /** Package-private constructor for deterministic unit testing. */
    EnvConfigProvider(Map<String, String> environment, Properties properties) {
        this.environment = Map.copyOf(environment);
        this.properties = properties;
    }

    @Override
    public String get(String key) {
        String fromEnv = environment.get(key);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return properties.getProperty(key);
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in =
                EnvConfigProvider.class.getClassLoader().getResourceAsStream(PROPERTIES_RESOURCE)) {
            if (in != null) {
                props.load(in);
                LOG.info("Loaded {} configuration entries from {}", props.size(), PROPERTIES_RESOURCE);
            } else {
                LOG.info("No {} found on classpath; relying on environment + defaults", PROPERTIES_RESOURCE);
            }
        } catch (IOException e) {
            LOG.warn("Failed to load {}; relying on environment + defaults", PROPERTIES_RESOURCE, e);
        }
        return props;
    }
}
