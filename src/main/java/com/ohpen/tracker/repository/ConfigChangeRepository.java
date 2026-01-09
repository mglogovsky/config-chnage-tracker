package com.ohpen.tracker.repository;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigChange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface ConfigChangeRepository extends JpaRepository<ConfigChange, UUID> {

    @Query("SELECT c FROM ConfigChange c WHERE " +
           "(:changeType IS NULL OR c.changeType = :changeType) AND " +
           "(:from IS NULL OR c.timestamp >= :from) AND " +
           "(:to IS NULL OR c.timestamp <= :to)")
    Page<ConfigChange> findByFilters(
        @Param("changeType") ChangeType changeType,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable
    );

    @Query("SELECT c FROM ConfigChange c WHERE c.configKey = :configKey ORDER BY c.timestamp DESC LIMIT 1")
    ConfigChange findLatestByConfigKey(@Param("configKey") String configKey);
}
