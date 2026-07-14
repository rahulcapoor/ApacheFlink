package com.fedex.etl.processor;

import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.exception.DeserializationException;
import com.fedex.etl.metrics.EtlMetrics;
import com.fedex.etl.source.RawShipmentRecord;
import org.apache.flink.streaming.api.functions.ProcessFunction;
import org.apache.flink.util.Collector;
import org.apache.flink.util.OutputTag;

/**
 * Deserializes raw JSON and validates it. Valid events are emitted to the main
 * output; malformed or invalid records are logged and routed to the dead-letter
 * side output ({@link #DEAD_LETTER}) — annotated with their partition/offset —
 * instead of failing the pipeline.
 *
 * <p>Non-serializable helpers are created lazily so the function stays
 * serializable for distribution across Flink tasks.
 */
public final class ShipmentDeserializationValidationFunction
        extends ProcessFunction<RawShipmentRecord, ShipmentEvent> {

    private static final long serialVersionUID = 1L;

    /** Side output carrying dead-letter payloads (reason + original message). */
    public static final OutputTag<String> DEAD_LETTER = new OutputTag<>("dead-letter") {};

    private transient JsonDeserializer deserializer;
    private transient JsonValidator validator;

    @Override
    public void processElement(RawShipmentRecord record, Context ctx, Collector<ShipmentEvent> out) {
        ensureInitialized();
        EtlMetrics.RECORDS_RECEIVED.inc();
        String origin = "p" + record.partition() + "@" + record.offset();
        try {
            ShipmentEvent event = deserializer.deserialize(record.payload());
            ValidationResult result = validator.validate(event);
            if (result.valid()) {
                out.collect(event);
            } else {
                EtlMetrics.RECORDS_FAILED.inc();
                ctx.output(
                        DEAD_LETTER,
                        "VALIDATION_FAILED [" + result.reason() + "] {" + origin + "} :: "
                                + record.payload());
            }
        } catch (DeserializationException e) {
            EtlMetrics.RECORDS_FAILED.inc();
            ctx.output(
                    DEAD_LETTER,
                    "DESERIALIZATION_FAILED [" + e.getMessage() + "] {" + origin + "} :: "
                            + record.payload());
        }
    }

    private void ensureInitialized() {
        if (deserializer == null) {
            deserializer = JsonDeserializer.create();
            validator = new JsonValidator();
        }
    }
}
