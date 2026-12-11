package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.CalculationRunRepository;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RunLocator {

    private final ScenarioRepository scenarios;
    private final CalculationRunRepository runs;

    public CalculationRun baselineRun() {
        return currentRun(Scenario.BASELINE_ID);
    }

    public CalculationRun currentRun(UUID scenarioId) {
        Scenario scenario = scenarios.findById(scenarioId).orElseThrow(() -> ApiException.notFound("Scenario not found."));
        UUID runId = scenario.getCurrentRunId();
        if (runId == null) {
            throw ApiException.notFound("The scenario has no calculation yet.");
        }
        return runs.findById(runId).orElseThrow(() -> ApiException.notFound("The scenario has no calculation yet."));
    }
}
