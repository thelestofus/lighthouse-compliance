package com.lighthouse.compliance.imports.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lighthouse.imports.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class ImportScheduler {

    private final ImportProcessingService processing;

    @Scheduled(fixedDelayString = "${lighthouse.imports.poll-interval}")
    void poll() {
        processing.processNextBatch();
    }
}
