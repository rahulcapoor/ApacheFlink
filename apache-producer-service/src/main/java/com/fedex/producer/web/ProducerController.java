package com.fedex.producer.web;

import com.fedex.producer.generator.EventGenerator;
import com.fedex.producer.model.ShipmentEventPayload;
import com.fedex.producer.publish.ContinuousPublisher;
import com.fedex.producer.publish.EventPublisher;
import com.fedex.producer.publish.PublishResult;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST API backing the Producer UI. */
@RestController
@RequestMapping("/api/producer")
public class ProducerController {

    private static final int MAX_BATCH = 10_000;

    private final EventPublisher publisher;
    private final EventGenerator generator;
    private final ContinuousPublisher continuousPublisher;

    public ProducerController(
            EventPublisher publisher,
            EventGenerator generator,
            ContinuousPublisher continuousPublisher) {
        this.publisher = publisher;
        this.generator = generator;
        this.continuousPublisher = continuousPublisher;
    }

    /** Generate and publish {@code count} random events (1, 10, 100, 1000, ...). */
    @PostMapping("/publish")
    public List<PublishResult> publish(@RequestParam(defaultValue = "1") int count) {
        int bounded = Math.max(1, Math.min(count, MAX_BATCH));
        return publisher.publishBatch(bounded);
    }

    /** Publish a caller-supplied event (JSON editor). Generates an eventId if absent. */
    @PostMapping("/publish/custom")
    public PublishResult publishCustom(@RequestBody ShipmentEventPayload payload) {
        ShipmentEventPayload withId =
                (payload.eventId() == null || payload.eventId().isBlank())
                        ? payload.withEventId(UUID.randomUUID().toString())
                        : payload;
        return publisher.publish(withId);
    }

    @PostMapping("/stream/start")
    public StreamStatus startStream(@RequestParam(defaultValue = "50") int ratePerSecond) {
        continuousPublisher.start(ratePerSecond);
        return status();
    }

    @PostMapping("/stream/stop")
    public StreamStatus stopStream() {
        continuousPublisher.stop();
        return status();
    }

    @GetMapping("/stream/status")
    public StreamStatus status() {
        return new StreamStatus(
                continuousPublisher.isRunning(), continuousPublisher.getRatePerSecond());
    }

    /** Preview a generated event without publishing. */
    @GetMapping("/sample")
    public ShipmentEventPayload sample() {
        return generator.next();
    }
}
