package com.lighthouse.compliance.views.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OperationLog {

    private final Clock clock;

    public Instant start() {
        return clock.instant();
    }

    public void success(String operation, UUID runId, int count, Instant started) {
        log.atInfo()
                .addKeyValue("operation", operation)
                .addKeyValue("outcome", "success")
                .addKeyValue("runId", runId)
                .addKeyValue("count", count)
                .addKeyValue("durationMs", Duration.between(started, clock.instant()).toMillis())
                .log("view.operation");
    }
}
