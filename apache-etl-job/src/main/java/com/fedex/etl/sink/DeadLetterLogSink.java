package com.fedex.etl.sink;

import org.apache.flink.streaming.api.functions.sink.SinkFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Terminal sink for the dead-letter stream. Logs malformed / invalid payloads so
 * they are observable without crashing the job. Swap for a Kafka/Blob DLQ sink
 * in production by implementing another {@link SinkFunction}.
 */
public final class DeadLetterLogSink implements SinkFunction<String> {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(DeadLetterLogSink.class);

    @Override
    public void invoke(String value, Context context) {
        LOG.warn("[DLQ] {}", value);
    }
}
