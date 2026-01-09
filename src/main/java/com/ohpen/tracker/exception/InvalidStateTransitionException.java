package com.ohpen.tracker.exception;

import com.ohpen.tracker.domain.ChangeType;
import lombok.Getter;

@Getter
public class InvalidStateTransitionException extends RuntimeException {

    private final String configKey;
    private final ChangeType attemptedOperation;
    private final String reason;

    public InvalidStateTransitionException(String configKey, ChangeType attemptedOperation, String reason) {
        super(String.format("Invalid state transition for config '%s': Cannot perform %s. %s", 
                configKey, attemptedOperation, reason));
        this.configKey = configKey;
        this.attemptedOperation = attemptedOperation;
        this.reason = reason;
    }
}
