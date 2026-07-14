package com.fedex.etl.sink;

import org.apache.flink.streaming.api.functions.sink.SinkFunction;

/**
 * Driven port for a streaming sink. Implementations build a Flink sink for a
 * specific store (PostgreSQL now; ADX, SingleStore, Kafka, Data Lake later).
 *
 * @param <T> element type consumed by the sink
 */
public interface SinkConnector<T> {

    /** @return a configured Flink sink function. */
    SinkFunction<T> createSink();

    /** @return operator name used in the Flink DAG / UI. */
    String name();
}
