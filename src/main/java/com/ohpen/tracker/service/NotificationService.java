package com.ohpen.tracker.service;

import com.ohpen.tracker.domain.ConfigChange;
import com.ohpen.tracker.dto.NotificationPayload;
import com.ohpen.tracker.exception.NotificationFailedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final RestClient restClient;
    private final String monitoringUrl;
    private final Counter successCounter;
    private final Counter failureCounter;
    private final Counter fallbackCounter;

    public NotificationService(
            MeterRegistry meterRegistry,
            @Value("${monitoring.service.url:http://localhost:8081}") String monitoringUrl) {
        this.restClient = RestClient.create();
        this.monitoringUrl = monitoringUrl;
        this.successCounter = Counter.builder("notifications.sent")
                .tag("status", "success")
                .register(meterRegistry);
        this.failureCounter = Counter.builder("notifications.sent")
                .tag("status", "failure")
                .register(meterRegistry);
        this.fallbackCounter = Counter.builder("notifications.fallback")
                .register(meterRegistry);
    }

    @CircuitBreaker(name = "notificationService", fallbackMethod = "notifyFallback")
    @Retry(name = "notificationService", fallbackMethod = "notifyFallback")
    public void notifyCriticalChange(ConfigChange change) {
        log.info("Sending notification to monitoring service for change: {}", change.getId());

        NotificationPayload payload = NotificationPayload.from(change);

        try {
            restClient.post()
                    .uri(monitoringUrl + "/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Successfully notified monitoring service about change: {} (key: {}, criticality: {})",
                    change.getId(), change.getConfigKey(), change.getCriticality());
            successCounter.increment();

        } catch (Exception e) {
            log.error("Failed to notify monitoring service: {}", e.getMessage());
            failureCounter.increment();
            throw new NotificationFailedException("Failed to send notification to monitoring service", e);
        }
    }

    public void notifyFallback(ConfigChange change, Throwable throwable) {
        log.warn("Notification fallback triggered for change: {}. Error: {}. Change will be queued for later retry.",
                change.getId(), throwable.getMessage());
        fallbackCounter.increment();
    }
}
