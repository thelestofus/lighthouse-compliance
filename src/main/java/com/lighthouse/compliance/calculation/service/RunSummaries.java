package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.dto.CalculationViews.RunStats;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunSummary;
import com.lighthouse.compliance.calculation.entity.CalculationRun;

final class RunSummaries {

    private RunSummaries() {
    }

    static RunSummary of(CalculationRun run, RunStats stats) {
        return new RunSummary(run.getId(), run.getScenarioId(), run.getReferenceDate(), run.getStatus().name(),
                run.getStartedAt(), run.getFinishedAt(), stats.population(), stats.obligations(), stats.people(), stats.rates());
    }
}
