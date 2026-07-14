package com.fedex.etl.strategy;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import org.apache.flink.streaming.api.datastream.DataStream;

/**
 * Partitions the stream by {@code shipmentId} so all events for one shipment are
 * processed by the same task (ordering / stateful use cases).
 */
public final class KeyByStrategy implements ProcessingStrategy {

    private static final long serialVersionUID = 1L;

    @Override
    public DataStream<ProcessedShipmentEvent> apply(DataStream<ProcessedShipmentEvent> stream) {
        return stream.keyBy(ProcessedShipmentEvent::shipmentId);
    }

    @Override
    public String name() {
        return "keyby";
    }
}
