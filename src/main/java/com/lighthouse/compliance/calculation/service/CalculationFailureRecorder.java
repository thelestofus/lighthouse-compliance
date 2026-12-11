package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.RunStatus;
import com.lighthouse.compliance.calculation.repository.CalculationRunRepository;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CalculationFailureRecorder {

    private final ScenarioRepository scenarios;
    private final CalculationRunRepository runs;
    private final JsonDocuments json;
    private final AuditService audit;
    private final Clock clock;

    @Transactional
    public void record(UUID scenarioId, Instant startedAt, String errorClass) {
        scenarios.findById(scenarioId).ifPresent(scenario -> {
            ScenarioParameters parameters = json.read(scenario.getParameters(), ScenarioParameters.class);
            CalculationRun run = runs.save(CalculationRun.builder()
                    .scenarioId(scenarioId)
                    .referenceDate(parameters.referenceDate())
                    .parameters(scenario.getParameters())
                    .status(RunStatus.FAILED)
                    .startedAt(startedAt)
                    .finishedAt(clock.instant())
                    .correlationId(CorrelationId.current())
                    .build());
            audit.recordSystem("CALCULATION_RUN", "SCENARIO", scenarioId.toString(), "failure",
                    Map.of("runId", run.getId().toString(), "errorClass", errorClass));
        });
    }
}
