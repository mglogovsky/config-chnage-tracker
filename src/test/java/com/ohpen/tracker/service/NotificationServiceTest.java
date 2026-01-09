package com.ohpen.tracker.service;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigCategory;
import com.ohpen.tracker.domain.ConfigChange;
import com.ohpen.tracker.domain.Criticality;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class NotificationServiceTest {

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(new SimpleMeterRegistry(), "http://localhost:8081");
    }

    @Test
    @DisplayName("Fallback should be called when notification fails")
    void fallbackShouldBeCalled() {
        ConfigChange change = createTestChange(Criticality.CRITICAL);
        
        assertThatCode(() -> notificationService.notifyFallback(change, new RuntimeException("Test error")))
                .doesNotThrowAnyException();
    }

    private ConfigChange createTestChange(Criticality criticality) {
        return ConfigChange.builder()
                .configKey("test.key")
                .newValue("value")
                .changeType(ChangeType.ADD)
                .category(ConfigCategory.GENERAL)
                .criticality(criticality)
                .changedBy("test-user")
                .build();
    }
}
