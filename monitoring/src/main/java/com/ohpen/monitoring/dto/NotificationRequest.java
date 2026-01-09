package com.ohpen.monitoring.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationRequest(
    UUID changeId,
    String configKey,
    String changeType,
    String category,
    String criticality,
    String newValue,
    String previousValue,
    String description,
    String changedBy,
    Instant timestamp
) {}
