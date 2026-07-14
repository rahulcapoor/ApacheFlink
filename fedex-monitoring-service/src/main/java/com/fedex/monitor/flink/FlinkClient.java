package com.fedex.monitor.flink;

import com.fedex.monitor.model.MonitorModels.FlinkStatus;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Thin proxy over the Flink REST API. Degrades gracefully: when the embedded job
 * is used (no REST) or the cluster is down, returns an "unavailable" status
 * rather than failing the dashboard.
 */
@Component
public class FlinkClient {

    private final RestClient rest;
    private final String baseUrl;

    public FlinkClient(@Value("${app.flink.rest-url}") String baseUrl) {
        this.baseUrl = baseUrl;
        this.rest = RestClient.builder().baseUrl(baseUrl).build();
    }

    public FlinkStatus status() {
        try {
            Map<?, ?> jobsOverview = rest.get().uri("/jobs/overview").retrieve().body(Map.class);
            Object jobsObj = jobsOverview == null ? null : jobsOverview.get("jobs");
            if (!(jobsObj instanceof List<?> jobs) || jobs.isEmpty()) {
                return new FlinkStatus(true, null, "NO_JOBS", null, "Connected to " + baseUrl);
            }
            Map<?, ?> job = (Map<?, ?>) jobs.get(0);
            String name = String.valueOf(job.get("name"));
            String state = String.valueOf(job.get("state"));
            return new FlinkStatus(true, name, state, null, "Connected to " + baseUrl);
        } catch (RuntimeException e) {
            return new FlinkStatus(
                    false,
                    null,
                    "UNAVAILABLE",
                    null,
                    "Flink REST not reachable at "
                            + baseUrl
                            + " (start the cluster: docker compose --profile cluster up -d).");
        }
    }
}
