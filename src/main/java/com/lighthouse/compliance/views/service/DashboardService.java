package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardData;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RunLocator runs;
    private final ViewCache cache;
    private final DashboardQueries queries;
    private final OperationLog operations;

    public DashboardData dashboard(UUID scenarioId, DashboardFilter filter) {
        Instant started = operations.start();
        CalculationRun run = scenarioId == null ? runs.baselineRun() : runs.currentRun(scenarioId);
        filter.period().ifPresent(period -> period.requireNotAfter(run.getReferenceDate()));
        DashboardData dashboard = cache.through("dashboard", run.getId(), filter.cacheScope(), DashboardData.class,
                () -> queries.dashboard(run, filter));
        operations.success("dashboard.view", run.getId(), dashboard.businessUnits().size(), started);
        return dashboard;
    }
}
