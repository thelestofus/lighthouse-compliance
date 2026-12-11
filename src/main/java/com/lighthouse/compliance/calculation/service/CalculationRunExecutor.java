package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.CalculationEngine;
import com.lighthouse.compliance.calculation.domain.CalculationResult;
import com.lighthouse.compliance.calculation.domain.PersonProfile;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunStats;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunSummary;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.RunStatus;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.CalculationRunRepository;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CalculationRunExecutor {

    private static final String TARGET_TYPE = "SCENARIO";
    private static final String ACTION = "CALCULATION_RUN";

    private final ScenarioRepository scenarios;
    private final CalculationRunRepository runs;
    private final CalculationInputLoader inputs;
    private final PersonRegistry personRegistry;
    private final RunResultWriter writer;
    private final RunEventPublisher runEvents;
    private final JsonDocuments json;
    private final AuditService audit;
    private final Clock clock;
    private final CalculationEngine engine = new CalculationEngine();

    @Transactional
    public RunSummary execute(UUID scenarioId, Optional<AuthenticatedUser> requester) {
        Scenario scenario = scenarios.lockById(scenarioId).orElseThrow(() -> ApiException.notFound("Scenario not found."));
        ScenarioParameters parameters = json.read(scenario.getParameters(), ScenarioParameters.class);
        CalculationRun run = runs.saveAndFlush(CalculationRun.builder()
                .scenarioId(scenarioId)
                .referenceDate(parameters.referenceDate())
                .parameters(scenario.getParameters())
                .status(RunStatus.RUNNING)
                .startedAt(clock.instant())
                .correlationId(CorrelationId.current())
                .build());
        CalculationResult result = engine.calculate(inputs.load(), parameters);
        Map<String, UUID> personIds = personRegistry.idsFor(result.population().people().stream().map(PersonProfile::key).toList());
        writer.write(run.getId(), result, personIds);
        if (scenario.isBaseline()) {
            runEvents.publish(run.getId(), Optional.ofNullable(scenario.getCurrentRunId()), parameters, result, personIds);
        }
        RunStats stats = RunStatsFactory.of(result);
        Instant finished = clock.instant();
        run.complete(json.write(stats), finished);
        scenario.pointToRun(run.getId(), finished);
        recordAudit(requester, scenarioId, run.getId(), stats.obligations().total());
        return RunSummaries.of(run, stats);
    }

    private void recordAudit(Optional<AuthenticatedUser> requester, UUID scenarioId, UUID runId, int obligations) {
        Map<String, String> details = Map.of("runId", runId.toString(), "obligations", String.valueOf(obligations));
        requester.ifPresentOrElse(user -> audit.record(user, ACTION, TARGET_TYPE, scenarioId.toString(), "success", details),
                () -> audit.recordSystem(ACTION, TARGET_TYPE, scenarioId.toString(), "success", details));
    }
}
