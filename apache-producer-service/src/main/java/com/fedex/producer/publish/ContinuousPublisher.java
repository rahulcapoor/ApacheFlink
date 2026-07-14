package com.fedex.producer.publish;

import com.fedex.producer.generator.EventGenerator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Manages a background thread that continuously publishes events at a target rate. */
@Component
public class ContinuousPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(ContinuousPublisher.class);

    private final EventPublisher publisher;
    private final EventGenerator generator;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile int ratePerSecond = 50;
    private ExecutorService executor;

    public ContinuousPublisher(EventPublisher publisher, EventGenerator generator) {
        this.publisher = publisher;
        this.generator = generator;
    }

    public synchronized void start(int ratePerSecond) {
        if (running.get()) {
            return;
        }
        this.ratePerSecond = Math.max(1, ratePerSecond);
        running.set(true);
        executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "continuous-publisher"));
        executor.submit(this::loop);
        LOG.info("Continuous publishing started at {} events/sec", this.ratePerSecond);
    }

    public synchronized void stop() {
        if (!running.get()) {
            return;
        }
        running.set(false);
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        LOG.info("Continuous publishing stopped");
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getRatePerSecond() {
        return ratePerSecond;
    }

    private void loop() {
        long delayNanos = 1_000_000_000L / ratePerSecond;
        while (running.get()) {
            publisher.publish(generator.next());
            LockSupport.parkNanos(delayNanos);
        }
    }
}
