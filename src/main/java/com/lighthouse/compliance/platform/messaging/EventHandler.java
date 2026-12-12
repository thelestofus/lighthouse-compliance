package com.lighthouse.compliance.platform.messaging;

public interface EventHandler {

    String eventType();

    void handle(EventEnvelope envelope);
}
