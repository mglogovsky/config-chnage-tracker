package com.ohpen.tracker.dto;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigCategory;
import com.ohpen.tracker.domain.ConfigChange;
import com.ohpen.tracker.domain.Criticality;

import java.time.Instant;
import java.util.UUID;

public record ConfigChangeResponse(
    UUID id,
    String configKey,
    String previousValue,
    String newValue,
    ChangeType changeType,
    ConfigCategory category,
    Criticality criticality,
    Instant timestamp,
    String description,
    String changedBy
) {
    public static ConfigChangeResponse from(ConfigChange entity) {
        return new ConfigChangeResponse(
            entity.getId(),
            entity.getConfigKey(),
            entity.getPreviousValue(),
            entity.getNewValue(),
            entity.getChangeType(),
            entity.getCategory(),
            entity.getCriticality(),
            entity.getTimestamp(),
            entity.getDescription(),
            entity.getChangedBy()
        );
    }
}
