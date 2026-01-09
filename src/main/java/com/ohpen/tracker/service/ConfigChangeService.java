package com.ohpen.tracker.service;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigChange;
import com.ohpen.tracker.dto.ConfigChangeResponse;
import com.ohpen.tracker.dto.CreateConfigChangeRequest;
import com.ohpen.tracker.dto.PagedResponse;
import com.ohpen.tracker.exception.ConfigChangeNotFoundException;
import com.ohpen.tracker.exception.InvalidStateTransitionException;
import com.ohpen.tracker.repository.ConfigChangeRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class ConfigChangeService {

    private static final Logger log = LoggerFactory.getLogger(ConfigChangeService.class);

    private final ConfigChangeRepository repository;
    private final NotificationService notificationService;
    private final Counter changesCreatedCounter;

    public ConfigChangeService(ConfigChangeRepository repository, 
                               NotificationService notificationService,
                               MeterRegistry meterRegistry) {
        this.repository = repository;
        this.notificationService = notificationService;
        this.changesCreatedCounter = Counter.builder("config.changes.created")
                .register(meterRegistry);
    }

    public ConfigChangeResponse createChange(CreateConfigChangeRequest request) {
        log.info("Creating config change: key={}, type={}, criticality={}", 
                request.configKey(), request.changeType(), request.criticality());

        ConfigChange latestChange = repository.findLatestByConfigKey(request.configKey());
        validateStateTransition(request, latestChange);

        String previousValue = determinePreviousValue(request.changeType(), latestChange);

        ConfigChange change = ConfigChange.builder()
                .configKey(request.configKey())
                .previousValue(previousValue)
                .newValue(request.newValue())
                .changeType(request.changeType())
                .category(request.category())
                .criticality(request.criticality())
                .description(request.description())
                .changedBy(request.changedBy())
                .build();

        ConfigChange saved = repository.save(change);
        changesCreatedCounter.increment();
        
        log.info("Config change created with id: {}", saved.getId());

        if (saved.requiresNotification()) {
            notificationService.notifyCriticalChange(saved);
        }

        return ConfigChangeResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ConfigChangeResponse getChangeById(UUID id) {
        log.debug("Fetching config change by id: {}", id);
        ConfigChange change = repository.findById(id)
                .orElseThrow(() -> new ConfigChangeNotFoundException(id));
        return ConfigChangeResponse.from(change);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ConfigChangeResponse> listChanges(ChangeType changeType, Instant from, Instant to, Pageable pageable) {
        log.debug("Listing config changes with filters: type={}, from={}, to={}", changeType, from, to);
        Page<ConfigChange> page = repository.findByFilters(changeType, from, to, pageable);
        Page<ConfigChangeResponse> responsePage = page.map(ConfigChangeResponse::from);
        return PagedResponse.from(responsePage);
    }

    private String determinePreviousValue(ChangeType changeType, ConfigChange latestChange) {
        return switch (changeType) {
            case ADD -> null;
            case UPDATE, DELETE -> latestChange != null ? latestChange.getNewValue() : null;
        };
    }

    private void validateStateTransition(CreateConfigChangeRequest request, ConfigChange latestChange) {
        String configKey = request.configKey();
        ChangeType changeType = request.changeType();
        
        switch (changeType) {
            case ADD -> {
                if (latestChange != null && latestChange.getChangeType() != ChangeType.DELETE) {
                    throw new InvalidStateTransitionException(configKey, changeType,
                            "Configuration already exists. Use UPDATE to modify it.");
                }
            }
            case UPDATE -> {
                if (latestChange == null) {
                    throw new InvalidStateTransitionException(configKey, changeType,
                            "Configuration does not exist. Use ADD to create it first.");
                }
                if (latestChange.getChangeType() == ChangeType.DELETE) {
                    throw new InvalidStateTransitionException(configKey, changeType,
                            "Configuration has been deleted. Use ADD to recreate it.");
                }
            }
            case DELETE -> {
                if (latestChange == null) {
                    throw new InvalidStateTransitionException(configKey, changeType,
                            "Configuration does not exist. Cannot delete non-existent configuration.");
                }
                if (latestChange.getChangeType() == ChangeType.DELETE) {
                    throw new InvalidStateTransitionException(configKey, changeType,
                            "Configuration is already deleted.");
                }
            }
        }
    }
}
