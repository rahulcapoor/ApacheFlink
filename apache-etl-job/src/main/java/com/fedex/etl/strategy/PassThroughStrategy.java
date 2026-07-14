package com.fedex.etl.strategy;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import org.apache.flink.streaming.api.datastream.DataStream;

/** Sends the stream straight to the sink with no repartitioning. */
public final class PassThroughStrategy implements ProcessingStrategy {

    private static final long serialVersionUID = 1L;

    @Override
    public DataStream<ProcessedShipmentEvent> apply(DataStream<ProcessedShipmentEvent> stream) {
        return stream;
    }

    @Override
    public String name() {
        return "passthrough";
    }
}
