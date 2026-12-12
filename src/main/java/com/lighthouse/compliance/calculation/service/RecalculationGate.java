package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.platform.web.ApiException;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
class RecalculationGate {

    private final Semaphore permits;
    private final int retryAfterSeconds;

    RecalculationGate(CalculationProperties properties) {
        this.permits = new Semaphore(properties.maxRunningRecalculations());
        this.retryAfterSeconds = properties.recalculationRetryAfterSeconds();
    }

    <T> T run(Supplier<T> recalculation) {
        if (!permits.tryAcquire()) {
            log.atWarn()
                    .addKeyValue("operation", "calculation.run")
                    .addKeyValue("outcome", "rate_limited")
                    .addKeyValue("limit", "running_recalculations")
                    .addKeyValue("retryAfterSeconds", retryAfterSeconds)
                    .log("calculation.rejected");
            throw ApiException.tooManyRequests("Another recalculation is running. Try again shortly.", retryAfterSeconds);
        }
        try {
            return recalculation.get();
        } finally {
            permits.release();
        }
    }
}
