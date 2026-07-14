package com.fedex.etl.processor;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.metrics.EtlMetrics;
import java.time.Clock;
import org.apache.flink.api.common.functions.MapFunction;

/**
 * Normalizes and enriches validated events. The {@link ShipmentTransformer} is
 * created lazily (it is cheap and keeps this function serializable).
 */
public final class ShipmentTransformationFunction
        implements MapFunction<ShipmentEvent, ProcessedShipmentEvent> {

    private static final long serialVersionUID = 1L;

    private final String processingVersion;
    private transient ShipmentTransformer transformer;

    public ShipmentTransformationFunction(String processingVersion) {
        this.processingVersion = processingVersion;
    }

    @Override
    public ProcessedShipmentEvent map(ShipmentEvent event) {
        if (transformer == null) {
            transformer = new ShipmentTransformer(processingVersion, Clock.systemUTC());
        }
        ProcessedShipmentEvent processed = transformer.transform(event);
        EtlMetrics.RECORDS_PROCESSED.inc();
        return processed;
    }
}
