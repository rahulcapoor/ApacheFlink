package com.fedex.etl.processor;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fedex.etl.domain.ShipmentEvent;
import com.fedex.etl.exception.DeserializationException;

/**
 * Jackson-backed JSON codec for {@link ShipmentEvent}. Constructed via
 * {@link #create()} so the underlying {@link ObjectMapper} is configured
 * consistently (Java time, lenient on unknown fields, ISO-8601 timestamps).
 */
public final class JsonDeserializer {

    private final ObjectMapper mapper;

    JsonDeserializer(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** @return a deserializer with a production-grade {@link ObjectMapper}. */
    public static JsonDeserializer create() {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return new JsonDeserializer(mapper);
    }

    /**
     * @throws DeserializationException if the payload is null, blank or not valid
     *     JSON for a {@link ShipmentEvent}.
     */
    public ShipmentEvent deserialize(String json) {
        if (json == null || json.isBlank()) {
            throw new DeserializationException("Empty payload", null);
        }
        try {
            return mapper.readValue(json, ShipmentEvent.class);
        } catch (Exception e) {
            throw new DeserializationException("Malformed shipment JSON", e);
        }
    }

    /** Serialize any value to JSON (used by the dummy producer). */
    public String serialize(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new DeserializationException("Failed to serialize value", e);
        }
    }
}
