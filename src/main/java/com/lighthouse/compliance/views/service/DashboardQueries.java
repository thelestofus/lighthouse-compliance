package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.repository.ComplianceTotal;
import com.lighthouse.compliance.calculation.repository.KpiResultRepository;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.calculation.repository.RateResultRepository;
import com.lighthouse.compliance.calculation.repository.StateCount;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.Percent;
import com.lighthouse.compliance.views.dto.TrainingViews.ComplianceHeadline;
import com.lighthouse.compliance.views.dto.TrainingViews.CourseRateRange;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardData;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardScopeData;
import com.lighthouse.compliance.views.dto.TrainingViews.DateRange;
import com.lighthouse.compliance.views.dto.TrainingViews.ObligationsSummary;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DashboardQueries {

    public static final String COMPANY_SCOPE = "all";

    private static final String DEFAULT_BUSINESS_UNIT = "CACIB";

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final KpiResultRepository kpiResults;
    private final RateResultRepository rateResults;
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
        return new DashboardData(run.getId(), run.getReferenceDate(), new DateRange(parameters.reportingStart(), parameters.reportingEnd()),
                coverage.coverage(), scopes(run, filter), businessUnits.rows(run.getId()));
    }

    private Map<String, DashboardScopeData> scopes(CalculationRun run, DashboardFilter filter) {
        Map<String, DashboardScopeData> scopes = new LinkedHashMap<>();
        for (DashboardFilter requested : List.of(DashboardFilter.of(null, null, null), DashboardFilter.of(DEFAULT_BUSINESS_UNIT, null, null), filter)) {
            scopes.computeIfAbsent(requested.scopeKey(), key -> scope(run, requested));
        }
        return scopes;
    }

    private DashboardScopeData scope(CalculationRun run, DashboardFilter filter) {
        ComplianceHeadline headline = headline(run, filter);
        Optional<List<KpiResult>> stored = storedKpis(run, filter);
        return new DashboardScopeData(headline, stored.map(kpiFactory::status).orElse(null),
                stored.map(results -> kpiFactory.kpis(results, headline)).orElse(List.of()));
    }

    private Optional<List<KpiResult>> storedKpis(CalculationRun run, DashboardFilter filter) {
        if (filter.personId() != null || filter.businessUnit() != null && filter.category() != null) {
            return Optional.empty();
        }
        if (filter.businessUnit() != null) {
            return Optional.of(kpiResults.findByRunIdAndScopeTypeAndScopeKey(run.getId(), ScopeType.BU, filter.businessUnit()));
        }
        if (filter.category() != null) {
            return Optional.of(kpiResults.findByRunIdAndScopeTypeAndScopeKey(run.getId(), ScopeType.CATEGORY, filter.category()));
        }
        return Optional.of(kpiResults.findByRunIdAndScopeTypeAndScopeKey(run.getId(), ScopeType.COMPANY, "ALL"));
    }

    private ComplianceHeadline headline(CalculationRun run, DashboardFilter filter) {
        Map<PersonState, Long> people = personResults.countByState(run.getId(), filter.businessUnit(), filter.category(), filter.personId())
                .stream().collect(Collectors.toMap(StateCount::getState, StateCount::getTotal));
        long compliant = people.getOrDefault(PersonState.COMPLIANT, 0L);
        long atRisk = people.getOrDefault(PersonState.AT_RISK, 0L);
        long nonCompliant = people.getOrDefault(PersonState.NON_COMPLIANT, 0L);
        long determinable = compliant + atRisk + nonCompliant;
        Map<ComplianceStatus, ComplianceTotal> totals = obligationResults
                .totalsByStatus(run.getId(), filter.businessUnit(), filter.category(), filter.personId()).stream()
                .collect(Collectors.toMap(ComplianceTotal::getStatus, total -> total));
        return new ComplianceHeadline(Percent.of(compliant + atRisk, determinable), compliant + atRisk, determinable, hoursToClear(totals),
                nonCompliant, atRisk, compliant, people.getOrDefault(PersonState.UNRESOLVED, 0L), obligations(run, filter, totals));
    }

    private static BigDecimal hoursToClear(Map<ComplianceStatus, ComplianceTotal> totals) {
        ComplianceTotal overdue = totals.get(ComplianceStatus.NON_COMPLIANT);
        return overdue == null || overdue.getHours() == null ? BigDecimal.ZERO : overdue.getHours();
    }

    private ObligationsSummary obligations(CalculationRun run, DashboardFilter filter, Map<ComplianceStatus, ComplianceTotal> totals) {
        long total = totals.values().stream().mapToLong(ComplianceTotal::getTotal).sum();
        ComplianceTotal overdue = totals.get(ComplianceStatus.NON_COMPLIANT);
        long conforming = total - (overdue == null ? 0 : overdue.getTotal());
        return new ObligationsSummary(Percent.of(conforming, total), conforming, total,
                filter.isCompany() ? courseRateRange(run) : null);
    }

    private CourseRateRange courseRateRange(CalculationRun run) {
        List<BigDecimal> rates = rateResults.findByRunIdAndRate(run.getId(), RateType.TRAINING).stream()
                .map(rate -> Percent.of(rate.getNumerator(), rate.getDenominator())).filter(rate -> rate != null).toList();
        return rates.isEmpty() ? null
                : new CourseRateRange(rates.stream().min(Comparator.naturalOrder()).orElseThrow(),
                        rates.stream().max(Comparator.naturalOrder()).orElseThrow());
    }
}
