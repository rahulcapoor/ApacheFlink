package com.fedex.etl.config;

import static com.fedex.etl.config.ConfigKeys.POSTGRES_DB;
import static com.fedex.etl.config.ConfigKeys.POSTGRES_HOST;
import static com.fedex.etl.config.ConfigKeys.POSTGRES_PASSWORD;
import static com.fedex.etl.config.ConfigKeys.POSTGRES_PORT;
import static com.fedex.etl.config.ConfigKeys.POSTGRES_USER;

import java.io.Serializable;

/** Immutable PostgreSQL connection settings. */
public record PostgresConfig(
        String host,
        int port,
        String database,
        String user,
        String password) implements Serializable {

    private static final long serialVersionUID = 1L;

    public static PostgresConfig from(ConfigProvider provider) {
        return new PostgresConfig(
                provider.getOrDefault(POSTGRES_HOST, "localhost"),
                provider.getInt(POSTGRES_PORT, 5432),
                provider.getOrDefault(POSTGRES_DB, "fedex_etl"),
                provider.getRequired(POSTGRES_USER),
                provider.getRequired(POSTGRES_PASSWORD));
    }

    /** @return the JDBC URL derived from host, port and database. */
    public String jdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + database;
    }
}
