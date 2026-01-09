package com.ohpen.tracker.repository;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigCategory;
import com.ohpen.tracker.domain.ConfigChange;
import com.ohpen.tracker.domain.Criticality;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ConfigChangeRepositoryTest {

    @Autowired
    private ConfigChangeRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("Should save and find by ID")
    void shouldSaveAndFindById() {
        ConfigChange change = createChange("test.key", ChangeType.ADD);
        ConfigChange saved = repository.save(change);
        assertThat(saved.getId()).isNotNull();
        assertThat(repository.findById(saved.getId())).isPresent();
    }

    @Test
    @DisplayName("Should find latest by config key")
    void shouldFindLatestByConfigKey() {
        String configKey = "versioned.key";
        repository.save(createChangeWithTimestamp(configKey, Instant.now().minus(2, ChronoUnit.HOURS)));
        ConfigChange latest = repository.save(createChangeWithTimestamp(configKey, Instant.now()));
        repository.save(createChangeWithTimestamp(configKey, Instant.now().minus(1, ChronoUnit.HOURS)));

        ConfigChange result = repository.findLatestByConfigKey(configKey);

        assertThat(result).isNotNull();
        assertThat(result.getTimestamp()).isEqualTo(latest.getTimestamp());
    }

    @Test
    @DisplayName("Should find by filters")
    void shouldFindByFilters() {
        Instant now = Instant.now();
        repository.save(createChange("credit.limit.max", ChangeType.ADD));
        repository.save(createChange("credit.limit.min", ChangeType.ADD));
        repository.save(createChange("approval.policy", ChangeType.UPDATE));

        Page<ConfigChange> result = repository.findByFilters(
                ChangeType.ADD,
                now.minus(1, ChronoUnit.HOURS),
                now.plus(1, ChronoUnit.HOURS),
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).hasSize(2);
    }

    private ConfigChange createChange(String configKey, ChangeType changeType) {
        return ConfigChange.builder()
                .configKey(configKey)
                .newValue("value")
                .changeType(changeType)
                .category(ConfigCategory.GENERAL)
                .criticality(Criticality.LOW)
                .changedBy("test-user")
                .build();
    }

    private ConfigChange createChangeWithTimestamp(String configKey, Instant timestamp) {
        return ConfigChange.builder()
                .configKey(configKey)
                .newValue("value")
                .changeType(ChangeType.ADD)
                .category(ConfigCategory.GENERAL)
                .criticality(Criticality.LOW)
                .changedBy("test-user")
                .timestamp(timestamp)
                .build();
    }
}
