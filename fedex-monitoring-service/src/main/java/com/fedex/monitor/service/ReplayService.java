package com.fedex.monitor.service;

import com.fedex.monitor.dao.MonitoringDao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/** Republishes a dead-letter payload back to Event Hub and records the attempt. */
@Service
public class ReplayService {

    private final MonitoringDao dao;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public ReplayService(
            MonitoringDao dao,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.eventhub.topic}") String topic) {
        this.dao = dao;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /** @return true if the event was found and republished. */
    public boolean replay(long dlqId) {
        String payload = dao.dlqPayload(dlqId);
        if (payload == null || payload.isBlank()) {
            return false;
        }
        kafkaTemplate.send(topic, payload);
        dao.markReplayed(dlqId);
        return true;
    }
}
