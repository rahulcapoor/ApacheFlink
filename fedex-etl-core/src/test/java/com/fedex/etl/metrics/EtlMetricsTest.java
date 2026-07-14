package com.fedex.etl.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class EtlMetricsTest {

    @Test
    void countersIncrement() {
        double before = EtlMetrics.RECORDS_RECEIVED.get();
        EtlMetrics.RECORDS_RECEIVED.inc();
        assertEquals(before + 1.0, EtlMetrics.RECORDS_RECEIVED.get());
    }

    @Test
    void gaugeSets() {
        EtlMetrics.KEYBY_PARTITION_COUNT.set(4);
        assertEquals(4.0, EtlMetrics.KEYBY_PARTITION_COUNT.get());
    }

    @Test
    void metricNamesDefined() {
        assertEquals("records_received_total", MetricNames.RECORDS_RECEIVED);
        assertEquals("records_inserted_total", MetricNames.RECORDS_INSERTED);
        assertNotNull(EtlMetrics.POSTGRES_WRITE_LATENCY);
    }
}
