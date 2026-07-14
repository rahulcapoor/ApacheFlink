package com.fedex.etl.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PostgresConfigTest {

    @Test
    void buildsJdbcUrlFromParts() {
        PostgresConfig config = new PostgresConfig("db-host", 6543, "fedex_etl", "u", "p");
        assertEquals("jdbc:postgresql://db-host:6543/fedex_etl", config.jdbcUrl());
    }
}
