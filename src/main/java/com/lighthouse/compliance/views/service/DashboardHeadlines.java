package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.repository.ComplianceTotal;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.calculation.repository.RateResultRepository;
import com.lighthouse.compliance.calculation.repository.StateCount;
import com.lighthouse.compliance.views.domain.Percent;
import com.lighthouse.compliance.views.dto.TrainingViews.ComplianceHeadline;
import com.lighthouse.compliance.views.dto.TrainingViews.CourseRateRange;
import com.lighthouse.compliance.views.dto.TrainingViews.ObligationsSummary;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DashboardHeadlines {

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final RateResultRepository rateResults;

    public ComplianceHeadline headline(CalculationRun run, DashboardFilter filter) {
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
