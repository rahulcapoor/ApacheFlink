package com.fedex.etl.strategy;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import java.io.Serializable;
import org.apache.flink.streaming.api.datastream.DataStream;

/**
 * Strategy for how the processed stream is partitioned before the sink.
 *
 * <p>Selected dynamically from configuration ({@code ENABLE_KEYBY}). Extend by
 * adding new implementations (e.g. rebalance, rescale, custom partitioner)
 * without touching the job wiring — Open/Closed Principle.
 */
public interface ProcessingStrategy extends Serializable {

    DataStream<ProcessedShipmentEvent> apply(DataStream<ProcessedShipmentEvent> stream);

    String name();

    /** Factory: choose the strategy from configuration. */
    static ProcessingStrategy of(boolean enableKeyBy) {
        return enableKeyBy ? new KeyByStrategy() : new PassThroughStrategy();
    }
}
