package com.lighthouse.compliance.imports;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.platform.messaging.EventHandler;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

@Component
class FailingEventHandler implements EventHandler {

    static final String EVENT_TYPE = "learning.test.failing";

    private final AtomicInteger calls = new AtomicInteger();

    @Override
    public String eventType() {
        return EVENT_TYPE;
    }

    @Override
    public void handle(EventEnvelope envelope) {
        calls.incrementAndGet();
        throw new IllegalStateException("Simulated failure");
    }

    int calls() {
        return calls.get();
    }
}
