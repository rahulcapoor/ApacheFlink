package com.fedex.etl.source;

import org.apache.flink.api.connector.source.Source;

/**
 * Driven port for a streaming source. Implementations build a Flink
 * {@link Source} for a specific technology (Event Hub, Kafka, Kinesis, ...),
 * keeping the job wiring technology-agnostic and open for extension.
 *
 * @param <T> element type produced by the source
 */
public interface SourceConnector<T> {

    /** @return a configured Flink source. */
    Source<T, ?, ?> createSource();

    /** @return operator name used in the Flink DAG / UI. */
    String name();
}
