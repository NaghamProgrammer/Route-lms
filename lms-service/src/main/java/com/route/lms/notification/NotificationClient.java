package com.route.lms.notification;

import com.route.lms.config.AppProperties;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

@Slf4j
@Component
public class NotificationClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI endpoint;
    private final String internalKey;
    private final Duration timeout;
    private final Semaphore permits;
    // Every call runs on its own cheap virtual thread
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public NotificationClient(AppProperties props, ObjectMapper objectMapper) {
        AppProperties.Notification cfg = props.notification();
        this.objectMapper = objectMapper;
        this.endpoint = URI.create(cfg.baseUrl() + "/internal/notifications");
        this.internalKey = cfg.internalKey();
        this.timeout = Duration.ofSeconds(cfg.timeoutSeconds());
        this.permits = new Semaphore(cfg.maxConcurrentCalls()); // at most 5 calls at the same time
        this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    /** Returns immediately: the HTTP call happens in the background. */
    public void send(String type, Map<String, Object> fields) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", type);
        payload.putAll(fields);
        executor.submit(() -> deliver(type, payload));
    }

    private void deliver(String type, Map<String, Object> payload) {
        boolean acquired = false;
        try {
            permits.acquire();
            acquired = true;
            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Key", internalKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                log.warn("Notification {} for user {} was rejected by notification-service: HTTP {}",
                        type, payload.get("userId"), response.statusCode());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Notification {} for user {} was interrupted", type, payload.get("userId"));
        } catch (Exception ex) {
            // Down, slow or broken: log it and carry on. The user's request has already succeeded
            log.warn("Could not deliver notification {} for user {}: {}", type, payload.get("userId"), ex.toString());
        } finally {
            if (acquired) {
                permits.release();
            }
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}