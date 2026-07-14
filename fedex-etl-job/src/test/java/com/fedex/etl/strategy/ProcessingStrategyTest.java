package com.fedex.etl.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import org.apache.flink.api.java.functions.KeySelector;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.KeyedStream;
import org.junit.jupiter.api.Test;

class ProcessingStrategyTest {

    @Test
    void factorySelectsKeyByWhenEnabled() {
        ProcessingStrategy strategy = ProcessingStrategy.of(true);
        assertInstanceOf(KeyByStrategy.class, strategy);
        assertEquals("keyby", strategy.name());
    }

    @Test
    void factorySelectsPassThroughWhenDisabled() {
        ProcessingStrategy strategy = ProcessingStrategy.of(false);
        assertInstanceOf(PassThroughStrategy.class, strategy);
        assertEquals("passthrough", strategy.name());
    }

    @Test
    @SuppressWarnings("unchecked")
    void passThroughReturnsSameStream() {
        DataStream<ProcessedShipmentEvent> stream = mock(DataStream.class);
        assertSame(stream, new PassThroughStrategy().apply(stream));
    }

    @Test
    @SuppressWarnings("unchecked")
    void keyByPartitionsStream() {
        DataStream<ProcessedShipmentEvent> stream = mock(DataStream.class);
        KeyedStream<ProcessedShipmentEvent, String> keyed = mock(KeyedStream.class);
        when(stream.keyBy(any(KeySelector.class))).thenReturn(keyed);

        assertSame(keyed, new KeyByStrategy().apply(stream));
    }
}
