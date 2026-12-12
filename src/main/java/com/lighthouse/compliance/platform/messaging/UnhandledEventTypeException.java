package com.lighthouse.compliance.platform.messaging;

public class UnhandledEventTypeException extends RuntimeException {

    public UnhandledEventTypeException(String message) {
        super(message);
    }
}
