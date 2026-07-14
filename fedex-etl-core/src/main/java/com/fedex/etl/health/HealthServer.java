package com.fedex.etl.health;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lightweight embedded HTTP server exposing {@code GET /health}. Aggregates the
 * registered {@link HealthCheck}s; overall status is UP only when every probe is
 * UP. Returns HTTP 200 when UP and 503 when DOWN.
 *
 * <p>Uses the JDK built-in {@link HttpServer} to avoid pulling a web framework.
 */
public final class HealthServer {

    private static final Logger LOG = LoggerFactory.getLogger(HealthServer.class);
    private static final String PATH = "/health";

    private final int port;
    private final List<HealthCheck> checks;
    private final ObjectMapper mapper = new ObjectMapper();

    private HttpServer server;

    public HealthServer(int port, List<HealthCheck> checks) {
        this.port = port;
        this.checks = List.copyOf(Objects.requireNonNull(checks, "checks"));
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext(PATH, this::handle);
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();
        LOG.info("Health endpoint started on :{}{}", port, PATH);
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            LOG.info("Health endpoint stopped");
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        Map<String, Object> checkResults = new LinkedHashMap<>();
        boolean allUp = true;
        for (HealthCheck check : checks) {
            HealthCheckResult result = check.check();
            allUp &= result.isUp();
            checkResults.put(
                    check.name(),
                    Map.of("status", result.status().name(), "detail", result.detail()));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", allUp ? HealthStatus.UP.name() : HealthStatus.DOWN.name());
        if (!checkResults.isEmpty()) {
            body.put("checks", checkResults);
        }

        byte[] payload = mapper.writeValueAsBytes(body);
        int statusCode = allUp ? 200 : 503;
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(payload);
        } catch (IOException e) {
            LOG.warn("Failed writing health response", e);
        }
    }

    // Exposed for unit testing the aggregation logic without opening a socket.
    static String render(ObjectMapper mapper, List<HealthCheck> checks) {
        try {
            Map<String, Object> checkResults = new LinkedHashMap<>();
            boolean allUp = true;
            for (HealthCheck check : checks) {
                HealthCheckResult result = check.check();
                allUp &= result.isUp();
                checkResults.put(
                        check.name(),
                        Map.of("status", result.status().name(), "detail", result.detail()));
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", allUp ? HealthStatus.UP.name() : HealthStatus.DOWN.name());
            body.put("checks", checkResults);
            return mapper.writeValueAsString(body);
        } catch (IOException e) {
            return "{\"status\":\"DOWN\"}";
        }
    }

    /** Charset helper kept for symmetry with the response writer. */
    static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
