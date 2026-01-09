package com.ohpen.tracker.service;

import com.ohpen.tracker.domain.*;
import com.ohpen.tracker.dto.ConfigChangeResponse;
import com.ohpen.tracker.dto.CreateConfigChangeRequest;
import com.ohpen.tracker.exception.ConfigChangeNotFoundException;
import com.ohpen.tracker.exception.InvalidStateTransitionException;
import com.ohpen.tracker.repository.ConfigChangeRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigChangeServiceTest {

    @Mock
    private ConfigChangeRepository repository;

    @Mock
    private NotificationService notificationService;

    private ConfigChangeService service;

    @BeforeEach
    void setUp() {
        service = new ConfigChangeService(repository, notificationService, new SimpleMeterRegistry());
    }

    @Nested
    @DisplayName("Create Change Tests")
    class CreateChangeTests {

        @Test
        @DisplayName("Should create ADD change for new config key")
        void shouldCreateAddChangeForNewKey() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "credit.limit.max",
                    "10000",
                    ChangeType.ADD,
                    ConfigCategory.CREDIT_LIMIT,
                    Criticality.MEDIUM,
                    "Initial credit limit",
                    "admin"
            );

            when(repository.findLatestByConfigKey("credit.limit.max")).thenReturn(null);
            when(repository.save(any(ConfigChange.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ConfigChangeResponse response = service.createChange(request);

            assertThat(response).isNotNull();
            assertThat(response.configKey()).isEqualTo("credit.limit.max");
            assertThat(response.newValue()).isEqualTo("10000");
            assertThat(response.previousValue()).isNull();
            assertThat(response.changeType()).isEqualTo(ChangeType.ADD);
            verify(repository).save(any(ConfigChange.class));
            verify(notificationService, never()).notifyCriticalChange(any());
        }

        @Test
        @DisplayName("Should auto-calculate previousValue on UPDATE from latest change")
        void shouldAutoCalculatePreviousValueOnUpdate() {
            ConfigChange existingChange = ConfigChange.builder()
                    .configKey("credit.limit.max")
                    .newValue("5000")
                    .changeType(ChangeType.ADD)
                    .category(ConfigCategory.CREDIT_LIMIT)
                    .criticality(Criticality.LOW)
                    .changedBy("admin")
                    .build();

            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "credit.limit.max",
                    "10000",
                    ChangeType.UPDATE,
                    ConfigCategory.CREDIT_LIMIT,
                    Criticality.MEDIUM,
                    "Increase credit limit",
                    "admin"
            );

            when(repository.findLatestByConfigKey("credit.limit.max")).thenReturn(existingChange);
            when(repository.save(any(ConfigChange.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ConfigChangeResponse response = service.createChange(request);

            assertThat(response.previousValue()).isEqualTo("5000");
            assertThat(response.newValue()).isEqualTo("10000");
        }

        @Test
        @DisplayName("Should notify for CRITICAL changes")
        void shouldNotifyForCriticalChanges() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "risk.threshold",
                    "0.8",
                    ChangeType.ADD,
                    ConfigCategory.RISK_PARAMETER,
                    Criticality.CRITICAL,
                    "Risk threshold update",
                    "admin"
            );

            when(repository.findLatestByConfigKey("risk.threshold")).thenReturn(null);
            when(repository.save(any(ConfigChange.class))).thenAnswer(invocation -> invocation.getArgument(0));

            service.createChange(request);

            verify(notificationService).notifyCriticalChange(any(ConfigChange.class));
        }

        @Test
        @DisplayName("Should throw exception when ADDing existing config")
        void shouldThrowWhenAddingExistingConfig() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "existing.config",
                    "value",
                    ChangeType.ADD,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Test",
                    "admin"
            );

            ConfigChange existingChange = ConfigChange.builder()
                    .configKey("existing.config")
                    .changeType(ChangeType.ADD)
                    .category(ConfigCategory.GENERAL)
                    .criticality(Criticality.LOW)
                    .changedBy("admin")
                    .build();

            when(repository.findLatestByConfigKey("existing.config")).thenReturn(existingChange);

            assertThatThrownBy(() -> service.createChange(request))
                    .isInstanceOf(InvalidStateTransitionException.class)
                    .hasMessageContaining("Configuration already exists");
        }

        @Test
        @DisplayName("Should throw exception when UPDATEing non-existent config")
        void shouldThrowWhenUpdatingNonExistentConfig() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "non.existent",
                    "new",
                    ChangeType.UPDATE,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Test",
                    "admin"
            );

            when(repository.findLatestByConfigKey("non.existent")).thenReturn(null);

            assertThatThrownBy(() -> service.createChange(request))
                    .isInstanceOf(InvalidStateTransitionException.class)
                    .hasMessageContaining("does not exist");
        }

        @Test
        @DisplayName("Should throw exception when DELETEing already deleted config")
        void shouldThrowWhenDeletingAlreadyDeletedConfig() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "deleted.config",
                    null,
                    ChangeType.DELETE,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Test",
                    "admin"
            );

            ConfigChange deletedChange = ConfigChange.builder()
                    .configKey("deleted.config")
                    .changeType(ChangeType.DELETE)
                    .category(ConfigCategory.GENERAL)
                    .criticality(Criticality.LOW)
                    .changedBy("admin")
                    .build();

            when(repository.findLatestByConfigKey("deleted.config")).thenReturn(deletedChange);

            assertThatThrownBy(() -> service.createChange(request))
                    .isInstanceOf(InvalidStateTransitionException.class)
                    .hasMessageContaining("already deleted");
        }

        @Test
        @DisplayName("Should allow ADD after DELETE")
        void shouldAllowAddAfterDelete() {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "recreated.config",
                    "new-value",
                    ChangeType.ADD,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Recreating config",
                    "admin"
            );

            ConfigChange deletedChange = ConfigChange.builder()
                    .configKey("recreated.config")
                    .changeType(ChangeType.DELETE)
                    .category(ConfigCategory.GENERAL)
                    .criticality(Criticality.LOW)
                    .changedBy("admin")
                    .build();

            when(repository.findLatestByConfigKey("recreated.config")).thenReturn(deletedChange);
            when(repository.save(any(ConfigChange.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ConfigChangeResponse response = service.createChange(request);

            assertThat(response).isNotNull();
            assertThat(response.changeType()).isEqualTo(ChangeType.ADD);
            assertThat(response.previousValue()).isNull();
        }
    }

    @Nested
    @DisplayName("Get Change By ID Tests")
    class GetChangeByIdTests {

        @Test
        @DisplayName("Should return change when found")
        void shouldReturnChangeWhenFound() {
            UUID id = UUID.randomUUID();
            ConfigChange change = ConfigChange.builder()
                    .configKey("test.key")
                    .newValue("value")
                    .changeType(ChangeType.ADD)
                    .category(ConfigCategory.GENERAL)
                    .criticality(Criticality.LOW)
                    .changedBy("admin")
                    .build();

            when(repository.findById(id)).thenReturn(Optional.of(change));

            ConfigChangeResponse response = service.getChangeById(id);

            assertThat(response).isNotNull();
            assertThat(response.configKey()).isEqualTo("test.key");
        }

        @Test
        @DisplayName("Should throw exception when not found")
        void shouldThrowWhenNotFound() {
            UUID id = UUID.randomUUID();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getChangeById(id))
                    .isInstanceOf(ConfigChangeNotFoundException.class);
        }
    }
}
