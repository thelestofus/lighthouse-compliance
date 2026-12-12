package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.repository.KpiResultRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScopeKpis {

    private final KpiResultRepository kpiResults;
    private final PeriodKpis periodKpis;

    public Optional<List<KpiResult>> periodResults(CalculationRun run, Optional<ReportingPeriod> period) {
        return period.map(requested -> periodKpis.calculate(run, requested));
    }

    public Optional<List<KpiResult>> of(CalculationRun run, DashboardFilter filter, Optional<List<KpiResult>> period) {
        if (filter.personId() != null) {
            return Optional.of(periodKpis.calculatePerson(run, filter.period(), filter.personId()));
        }
        if (filter.businessUnit() != null && filter.category() != null) {
            return Optional.empty();
        }
        TraceScope scope = scopeOf(filter);
        return Optional.of(period.map(results -> inScope(results, scope))
                .orElseGet(() -> kpiResults.findByRunIdAndScopeTypeAndScopeKey(run.getId(), scope.type(), scope.key())));
    }

    private static TraceScope scopeOf(DashboardFilter filter) {
        if (filter.businessUnit() != null) {
            return TraceScope.of(ScopeType.BU, filter.businessUnit());
        }
        if (filter.category() != null) {
            return TraceScope.of(ScopeType.CATEGORY, filter.category());
        }
        return TraceScope.of(ScopeType.COMPANY, null);
    }

    static List<KpiResult> inScope(List<KpiResult> results, TraceScope scope) {
        return results.stream().filter(result -> result.getScopeType() == scope.type() && result.getScopeKey().equals(scope.key())).toList();
    }
}
