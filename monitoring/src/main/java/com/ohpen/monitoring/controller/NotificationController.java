package com.ohpen.monitoring.controller;

import com.ohpen.monitoring.domain.Notification;
import com.ohpen.monitoring.dto.NotificationRequest;
import com.ohpen.monitoring.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);
    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receiveNotification(@RequestBody NotificationRequest request) {
        log.info("Received notification for change: {} (key: {}, criticality: {})", 
                request.changeId(), request.configKey(), request.criticality());

        if (repository.existsByChangeId(request.changeId())) {
            log.warn("Duplicate notification for change: {}", request.changeId());
            return ResponseEntity.ok(Map.of("status", "duplicate", "message", "Notification already received"));
        }

        Notification notification = Notification.builder()
                .changeId(request.changeId())
                .configKey(request.configKey())
                .changeType(request.changeType())
                .category(request.category())
                .criticality(request.criticality())
                .newValue(request.newValue())
                .previousValue(request.previousValue())
                .description(request.description())
                .changedBy(request.changedBy())
                .changeTimestamp(request.timestamp())
                .build();

        repository.save(notification);
        log.info("Notification saved successfully for change: {}", request.changeId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("status", "received", "message", "Notification stored successfully"));
    }

    @GetMapping
    public ResponseEntity<List<Notification>> getAllNotifications() {
        return ResponseEntity.ok(repository.findAllByOrderByReceivedAtDesc());
    }
}
