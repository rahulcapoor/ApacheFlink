package com.fedex.etl.source;

import java.io.Serializable;

/**
 * Raw Event Hub record carrying the JSON payload plus the Kafka metadata needed
 * for checkpointing (partition + offset).
 */
public record RawShipmentRecord(String payload, int partition, long offset) implements Serializable {

    private static final long serialVersionUID = 1L;
}
