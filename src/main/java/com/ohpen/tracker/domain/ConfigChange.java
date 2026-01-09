package com.ohpen.tracker.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "config_changes", indexes = {
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_change_type", columnList = "changeType")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfigChange {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String configKey;

    @Column(length = 4000)
    private String previousValue;

    @Column(length = 4000)
    private String newValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChangeType changeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConfigCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Criticality criticality;

    @Builder.Default
    @Column(nullable = false)
    private Instant timestamp = Instant.now();

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private String changedBy;

    @Version
    private Long version;

    public boolean requiresNotification() {
        return criticality == Criticality.HIGH || criticality == Criticality.CRITICAL;
    }
}
