package com.ohpen.monitoring.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID changeId;

    @Column(nullable = false)
    private String configKey;

    @Column(nullable = false)
    private String changeType;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String criticality;

    private String newValue;

    private String previousValue;

    private String description;

    @Column(nullable = false)
    private String changedBy;

    @Column(nullable = false)
    private Instant changeTimestamp;

    @Builder.Default
    @Column(nullable = false)
    private Instant receivedAt = Instant.now();
}
