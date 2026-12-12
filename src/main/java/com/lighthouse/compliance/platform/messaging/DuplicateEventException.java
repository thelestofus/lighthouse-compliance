package com.lighthouse.compliance.platform.messaging;

public class DuplicateEventException extends RuntimeException {

    public DuplicateEventException(Throwable cause) {
        super("Event was already processed", cause);
    }
}
