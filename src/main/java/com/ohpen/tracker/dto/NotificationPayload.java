package com.ohpen.tracker.dto;

import com.ohpen.tracker.domain.ConfigChange;

import java.time.Instant;
import java.util.UUID;

public record NotificationPayload(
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
) {
    public static NotificationPayload from(ConfigChange change) {
        return new NotificationPayload(
            change.getId(),
            change.getConfigKey(),
            change.getChangeType().name(),
            change.getCategory().name(),
            change.getCriticality().name(),
            change.getNewValue(),
            change.getPreviousValue(),
            change.getDescription(),
            change.getChangedBy(),
            change.getTimestamp()
        );
    }
}
