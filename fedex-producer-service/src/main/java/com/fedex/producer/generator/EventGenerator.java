package com.fedex.producer.generator;

import com.fedex.producer.model.ShipmentEventPayload;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** Generates randomized FedEx shipment events with a fresh {@code eventId}. */
@Component
public class EventGenerator {

    private static final String[] ORIGINS = {"MEM", "IND", "OAK", "EWR", "LAX", "ORD"};
    private static final String[] DESTINATIONS = {"DFW", "ATL", "DEN", "SEA", "MIA", "BOS"};
    private static final String[] STATUSES = {
        "CREATED", "PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED", "EXCEPTION"
    };
    private static final String[] SERVICE_TYPES = {
        "PRIORITY_OVERNIGHT", "STANDARD_OVERNIGHT", "TWO_DAY", "GROUND", "FIRST_OVERNIGHT"
    };
    private static final String[] SCAN_LOCATIONS = {
        "MEM_HUB", "IND_HUB", "OAK_HUB", "EWR_RAMP", "LAX_STATION", "ORD_GATEWAY"
    };

    public ShipmentEventPayload next() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new ShipmentEventPayload(
                UUID.randomUUID().toString(),
                "FDX" + (100_000 + random.nextInt(900_000)),
                trackingNumber(random),
                ORIGINS[random.nextInt(ORIGINS.length)],
                DESTINATIONS[random.nextInt(DESTINATIONS.length)],
                STATUSES[random.nextInt(STATUSES.length)],
                round(random.nextDouble(0.5, 75.0)),
                SERVICE_TYPES[random.nextInt(SERVICE_TYPES.length)],
                Instant.now(),
                SCAN_LOCATIONS[random.nextInt(SCAN_LOCATIONS.length)]);
    }

    private static String trackingNumber(ThreadLocalRandom random) {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
