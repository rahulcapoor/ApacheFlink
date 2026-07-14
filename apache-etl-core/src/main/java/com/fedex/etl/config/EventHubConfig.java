package com.fedex.etl.config;

import static com.fedex.etl.config.ConfigKeys.EVENT_HUB_BOOTSTRAP_SERVERS;
import static com.fedex.etl.config.ConfigKeys.EVENT_HUB_CONNECTION_STRING;
import static com.fedex.etl.config.ConfigKeys.EVENT_HUB_CONSUMER_GROUP;
import static com.fedex.etl.config.ConfigKeys.EVENT_HUB_TOPIC;

import java.io.Serializable;

/** Immutable Azure Event Hub (Kafka endpoint) settings. */
public record EventHubConfig(
        String bootstrapServers,
        String connectionString,
        String topic,
        String consumerGroup) implements Serializable {

    private static final long serialVersionUID = 1L;

    public static EventHubConfig from(ConfigProvider provider) {
        return new EventHubConfig(
                provider.getRequired(EVENT_HUB_BOOTSTRAP_SERVERS),
                provider.getRequired(EVENT_HUB_CONNECTION_STRING),
                provider.getOrDefault(EVENT_HUB_TOPIC, "shipment-events"),
                provider.getOrDefault(EVENT_HUB_CONSUMER_GROUP, "$Default"));
    }
}
