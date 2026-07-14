package com.fedex.etl.ingestion;

import com.fedex.etl.config.EventHubConfig;
import com.fedex.etl.config.IngestionConfig;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.processor.JsonDeserializer;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * High-throughput ingestion service. Spawns {@code workers} (>= 5) concurrent
 * producer threads that together sustain the configured target rate
 * (default 2000 records/sec) into Azure Event Hub. Each worker paces itself to
 * its share of the target rate.
 */
public final class IngestionService {

    private static final Logger LOG = LoggerFactory.getLogger(IngestionService.class);
    private static final String USERNAME = "$ConnectionString";
    private static final String STRING_SERIALIZER =
            "org.apache.kafka.common.serialization.StringSerializer";

    private final EventHubConfig eventHubConfig;
    private final IngestionConfig ingestionConfig;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public IngestionService(EventHubConfig eventHubConfig, IngestionConfig ingestionConfig) {
        this.eventHubConfig = Objects.requireNonNull(eventHubConfig, "eventHubConfig");
        this.ingestionConfig = Objects.requireNonNull(ingestionConfig, "ingestionConfig");
    }

    /** Signals all workers to stop (called from a shutdown hook). */
    public void stop() {
        running.set(false);
    }

    public void run() throws InterruptedException {
        int workers = ingestionConfig.workers();
        Properties props = producerProperties();
        AtomicLong total = new AtomicLong();
        CountDownLatch done = new CountDownLatch(workers);
        ExecutorService pool = Executors.newFixedThreadPool(workers);

        LOG.info(
                "Starting ingestion: workers={}, targetRps={}, durationSeconds={}, topic={}",
                workers,
                ingestionConfig.targetRecordsPerSecond(),
                ingestionConfig.durationSeconds(),
                eventHubConfig.topic());

        for (int i = 0; i < workers; i++) {
            pool.submit(() -> worker(props, total, done));
        }

        if (ingestionConfig.durationSeconds() > 0) {
            Thread.sleep(TimeUnit.SECONDS.toMillis(ingestionConfig.durationSeconds()));
            running.set(false);
        }

        done.await();
        pool.shutdown();
        if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
        LOG.info("Ingestion complete: published {} events", total.get());
    }

    private void worker(Properties props, AtomicLong total, CountDownLatch done) {
        JsonDeserializer codec = JsonDeserializer.create();
        ShipmentEventGenerator generator = new ShipmentEventGenerator();
        long delayNanos = 1_000_000_000L / ingestionConfig.recordsPerSecondPerWorker();
        String topic = eventHubConfig.topic();
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            while (running.get()) {
                ShipmentEvent event = generator.next();
                producer.send(new ProducerRecord<>(topic, event.shipmentId(), codec.serialize(event)));
                long count = total.incrementAndGet();
                if (count % 1_000 == 0) {
                    LOG.info("Published {} events", count);
                }
                LockSupport.parkNanos(delayNanos);
            }
            producer.flush();
        } catch (RuntimeException e) {
            LOG.error("Ingestion worker failed", e);
        } finally {
            done.countDown();
        }
    }

    private Properties producerProperties() {
        Properties props = new Properties();
        props.setProperty("bootstrap.servers", eventHubConfig.bootstrapServers());
        props.setProperty("security.protocol", "SASL_SSL");
        props.setProperty("sasl.mechanism", "PLAIN");
        props.setProperty(
                "sasl.jaas.config",
                "org.apache.kafka.common.security.plain.PlainLoginModule required "
                        + "username=\"" + USERNAME + "\" "
                        + "password=\"" + eventHubConfig.connectionString() + "\";");
        props.setProperty("key.serializer", STRING_SERIALIZER);
        props.setProperty("value.serializer", STRING_SERIALIZER);
        props.setProperty("acks", "all");
        props.setProperty("enable.idempotence", "true");
        // Throughput tuning: batch and briefly linger to amortize round trips.
        props.setProperty("linger.ms", "20");
        props.setProperty("batch.size", "65536");
        return props;
    }
}
