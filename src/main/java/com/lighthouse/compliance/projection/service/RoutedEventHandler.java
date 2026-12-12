package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.platform.messaging.EventHandler;
import java.util.function.Consumer;

record RoutedEventHandler(String eventType, Consumer<EventEnvelope> action) implements EventHandler {

    @Override
    public void handle(EventEnvelope envelope) {
        action.accept(envelope);
    }
}
