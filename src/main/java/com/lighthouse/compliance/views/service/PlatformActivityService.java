package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.repository.ActivityIdentityRepository;
import com.lighthouse.compliance.calculation.repository.PlatformActivityTotals;
import com.lighthouse.compliance.views.dto.EmployeeViews.PlatformActivity;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlatformActivityService {

    private final RunLocator runs;
    private final CallerResolver callers;
    private final ActivityIdentityRepository identities;
    private final OperationLog operations;

    @Transactional(readOnly = true)
    public List<PlatformActivity> ofCaller() {
        Instant started = operations.start();
        CalculationRun run = runs.baselineRun();
        Caller caller = callers.resolve();
        List<PlatformActivity> activity = identities.summarizeByProvider(run.getId(), caller.personId(), ResolutionStatus.RESOLVED)
                .stream().map(PlatformActivityService::toView).toList();
        operations.success("employee.platformActivity", run.getId(), activity.size(), started);
        return activity;
    }

    private static PlatformActivity toView(PlatformActivityTotals totals) {
        return new PlatformActivity(totals.getProvider().name(), totals.getRecords(), totals.getLastActivityOn(), totals.getHours());
    }
}
