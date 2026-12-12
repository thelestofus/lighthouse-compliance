package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.dto.TrainingViews.ComplianceHeadline;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardData;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardScopeData;
import com.lighthouse.compliance.views.dto.TrainingViews.DateRange;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DashboardQueries {

    public static final String COMPANY_SCOPE = "all";

    private static final String DEFAULT_BUSINESS_UNIT = "CACIB";

    private final PersonResultRepository personResults;
    private final DashboardHeadlines headlines;
    private final ScopeKpis scopeKpis;
    private final DashboardKpiFactory kpiFactory;
    private final BusinessUnitRows businessUnits;
    private final CoverageReader coverage;
    private final JsonDocuments json;

    @Transactional(readOnly = true)
    public DashboardData dashboard(CalculationRun run, DashboardFilter filter) {
        if (filter.personId() != null && personResults.findByRunIdAndPersonId(run.getId(), filter.personId()).isEmpty()) {
            throw ApiException.notFound("Person not found.");
        }
        ScenarioParameters parameters = json.read(run.getParameters(), ScenarioParameters.class);
        DateRange reportingInterval = new DateRange(parameters.reportingStart(), parameters.reportingEnd());
        DateRange interval = filter.period().map(period -> new DateRange(period.from(), period.to())).orElse(reportingInterval);
        return new DashboardData(run.getId(), run.getReferenceDate(), interval, reportingInterval, coverage.coverage(),
                scopes(run, filter), businessUnits.rows(run.getId()));
    }

    private Map<String, DashboardScopeData> scopes(CalculationRun run, DashboardFilter filter) {
        Optional<List<KpiResult>> periodResults = scopeKpis.periodResults(run, filter.period());
        Map<String, DashboardScopeData> scopes = new LinkedHashMap<>();
        for (DashboardFilter requested : List.of(DashboardFilter.of(null, null, null), DashboardFilter.of(DEFAULT_BUSINESS_UNIT, null, null), filter)) {
            scopes.computeIfAbsent(requested.scopeKey(), key -> scope(run, requested, periodResults));
        }
        return scopes;
    }

    private DashboardScopeData scope(CalculationRun run, DashboardFilter filter, Optional<List<KpiResult>> periodResults) {
        ComplianceHeadline headline = headlines.headline(run, filter);
        Optional<List<KpiResult>> kpis = scopeKpis.of(run, filter, periodResults);
        return new DashboardScopeData(headline, kpis.map(kpiFactory::status).orElse(null),
                kpis.map(results -> kpiFactory.kpis(results, headline)).orElse(List.of()));
    }
}
