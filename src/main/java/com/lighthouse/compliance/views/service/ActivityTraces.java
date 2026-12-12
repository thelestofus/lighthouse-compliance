package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.repository.ActivityIdentityRepository;
import com.lighthouse.compliance.calculation.repository.KpiResultRepository;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.dto.TrainingViews.KpiTrace;
import com.lighthouse.compliance.views.dto.TrainingViews.TraceRecord;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActivityTraces {

    private final KpiResultRepository kpiResults;
    private final ActivityIdentityRepository activityIdentities;
    private final PeriodKpis periodKpis;
    private final Provenances provenances;
    private final JsonDocuments json;

    public KpiTrace trace(CalculationRun run, String kpi, TraceScope scope, Optional<ReportingPeriod> period, Pageable pageable) {
        ReportingPeriod window = period.orElseGet(() -> runWindow(run));
        KpiResult result = result(run, kpi, scope, period).orElseThrow(() -> ApiException.notFound("KPI not found."));
        Page<LearningActivity> found = activityIdentities.findActivitiesInScope(run.getId(), scope.businessUnit(), scope.category(), scope.personId(),
                ResolutionStatus.RESOLVED, window.from(), window.to(), pageable);
        Map<UUID, List<ActivitySource>> sources = provenances.ofActivities(found.stream().map(LearningActivity::getId).toList());
        List<TraceRecord> records = found.stream().map(activity -> new TraceRecord("ACTIVITY", activity.getId(), null, null,
                status(activity), null, activity.getObservedHours(), activity.getActivityDate(),
                KpiTraceService.sourcesOf(sources, activity.getId()))).toList();
        return new KpiTrace(kpi, scope.type().name(), scope.key(), run.getId(), result.getValue(), null, null,
                KpiTraceService.page(found, records));
    }

    private ReportingPeriod runWindow(CalculationRun run) {
        ScenarioParameters parameters = json.read(run.getParameters(), ScenarioParameters.class);
        return new ReportingPeriod(parameters.reportingStart(), parameters.reportingEnd());
    }

    private Optional<KpiResult> result(CalculationRun run, String kpi, TraceScope scope, Optional<ReportingPeriod> period) {
        if (scope.type() == ScopeType.PERSON) {
            return periodKpis.calculatePerson(run, period, scope.personId()).stream().filter(result -> result.getKpi().equals(kpi)).findFirst();
        }
        return period.map(requested -> periodKpi(run, kpi, scope, requested)).orElseGet(() -> storedKpi(run, kpi, scope));
    }

    private Optional<KpiResult> storedKpi(CalculationRun run, String kpi, TraceScope scope) {
        return kpiResults.findByRunIdAndKpiAndScopeTypeAndScopeKey(run.getId(), kpi, scope.type(), scope.key());
    }

    private Optional<KpiResult> periodKpi(CalculationRun run, String kpi, TraceScope scope, ReportingPeriod period) {
        return ScopeKpis.inScope(periodKpis.calculate(run, period), scope).stream().filter(result -> result.getKpi().equals(kpi)).findFirst();
    }

    private static String status(LearningActivity activity) {
        if (activity.isCompleted()) {
            return "Completed";
        }
        boolean started = positive(activity.getProgressPercent()) || positive(activity.getObservedHours());
        return started ? "In Progress" : "Not Started";
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }
}
