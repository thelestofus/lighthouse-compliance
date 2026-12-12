package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.dto.CalculationViews.RunSummary;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class CalculationService {

    private final CalculationRunExecutor executor;
    private final CalculationFailureRecorder failures;
    private final RecalculationGate gate;
    private final Clock clock;

    public RunSummary recalculate(AuthenticatedUser user, UUID scenarioId) {
        return gate.run(() -> run(scenarioId, Optional.of(user)));
    }

    public void recalculateBaselineAfterImport() {
        try {
            run(Scenario.BASELINE_ID, Optional.empty());
        } catch (RuntimeException exception) {
            log.atError()
                    .setCause(exception)
                    .addKeyValue("operation", "calculation.run")
                    .addKeyValue("outcome", "failed")
                    .addKeyValue("scenarioId", Scenario.BASELINE_ID)
                    .addKeyValue("errorClass", exception.getClass().getSimpleName())
                    .log("calculation.failed");
        }
    }

    private RunSummary run(UUID scenarioId, Optional<AuthenticatedUser> requester) {
        Instant started = clock.instant();
        try {
            RunSummary summary = executor.execute(scenarioId, requester);
            logCompleted(summary, started);
            return summary;
        } catch (RuntimeException exception) {
            failures.record(scenarioId, started, exception.getClass().getSimpleName());
            throw exception;
        }
    }

    private void logCompleted(RunSummary summary, Instant started) {
        log.atInfo()
                .addKeyValue("operation", "calculation.run")
                .addKeyValue("outcome", "success")
                .addKeyValue("scenarioId", summary.scenarioId())
                .addKeyValue("runId", summary.runId())
                .addKeyValue("count", summary.obligations().total())
                .addKeyValue("durationMs", Duration.between(started, clock.instant()).toMillis())
                .log("calculation.completed");
    }
}
