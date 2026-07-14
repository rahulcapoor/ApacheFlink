package com.fedex.etl.ingestion;

import com.fedex.etl.config.ConfigProvider;
import com.fedex.etl.config.EnvConfigProvider;
import com.fedex.etl.config.EventHubConfig;
import com.fedex.etl.config.IngestionConfig;

/**
 * Entry point for the independent ingestion service.
 *
 * <p>Run: {@code java -jar apache-etl-ingestion.jar} (or {@code ./gradlew
 * :apache-etl-ingestion:run}). Configuration comes entirely from the environment
 * (see {@code INGESTION_*} and {@code EVENT_HUB_*}).
 */
public final class IngestionApplication {

    private IngestionApplication() {
        throw new AssertionError("No instances.");
    }

    public static void main(String[] args) throws InterruptedException {
        ConfigProvider provider = new EnvConfigProvider();
        EventHubConfig eventHubConfig = EventHubConfig.from(provider);
        IngestionConfig ingestionConfig = IngestionConfig.from(provider);

        IngestionService service = new IngestionService(eventHubConfig, ingestionConfig);
        Runtime.getRuntime().addShutdownHook(new Thread(service::stop, "ingestion-shutdown"));
        service.run();
    }
}
