package com.ohpen.tracker.dto;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigCategory;
import com.ohpen.tracker.domain.Criticality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateConfigChangeRequest(
    @NotBlank(message = "Config key is required")
    @Size(max = 255, message = "Config key must not exceed 255 characters")
    String configKey,

    @Size(max = 4000, message = "New value must not exceed 4000 characters")
    String newValue,

    @NotNull(message = "Change type is required")
    ChangeType changeType,

    @NotNull(message = "Category is required")
    ConfigCategory category,

    @NotNull(message = "Criticality is required")
    Criticality criticality,

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    String description,

    @NotBlank(message = "Changed by is required")
    @Size(max = 255, message = "Changed by must not exceed 255 characters")
    String changedBy
) {
}
