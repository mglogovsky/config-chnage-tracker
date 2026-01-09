package com.ohpen.tracker.controller;

import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.dto.ConfigChangeResponse;
import com.ohpen.tracker.dto.CreateConfigChangeRequest;
import com.ohpen.tracker.dto.PagedResponse;
import com.ohpen.tracker.service.ConfigChangeService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/config-changes")
public class ConfigChangeController {

    private static final Logger log = LoggerFactory.getLogger(ConfigChangeController.class);
    private final ConfigChangeService configChangeService;

    public ConfigChangeController(ConfigChangeService configChangeService) {
        this.configChangeService = configChangeService;
    }

    @PostMapping
    public ResponseEntity<ConfigChangeResponse> createChange(@Valid @RequestBody CreateConfigChangeRequest request) {
        log.info("REST request to create config change: {}", request.configKey());
        ConfigChangeResponse response = configChangeService.createChange(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConfigChangeResponse> getChangeById(@PathVariable UUID id) {
        log.debug("REST request to get config change: {}", id);
        ConfigChangeResponse response = configChangeService.getChangeById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ConfigChangeResponse>> listChanges(
            @RequestParam(required = false) ChangeType changeType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.debug("REST request to list config changes");
        Sort sort = sortDir.equalsIgnoreCase("asc") 
                ? Sort.by(sortBy).ascending() 
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);
        PagedResponse<ConfigChangeResponse> response = configChangeService.listChanges(changeType, from, to, pageable);
        return ResponseEntity.ok(response);
    }
}
