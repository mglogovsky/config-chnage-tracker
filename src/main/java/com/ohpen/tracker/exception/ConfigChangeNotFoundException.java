package com.ohpen.tracker.exception;

import lombok.Getter;

import java.util.UUID;

@Getter
public class ConfigChangeNotFoundException extends RuntimeException {
    
    private final UUID id;

    public ConfigChangeNotFoundException(UUID id) {
        super("Configuration change not found with id: " + id);
        this.id = id;
    }
}
