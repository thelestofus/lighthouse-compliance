package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.repository.ComplianceTotal;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.calculation.repository.RateResultRepository;
import com.lighthouse.compliance.calculation.repository.StateCount;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TraceRates {

    private static final List<PersonState> APPLICABLE_STATES = List.of(PersonState.NON_COMPLIANT, PersonState.AT_RISK,
            PersonState.COMPLIANT);

    private final RateResultRepository rateResults;
    private final ObligationResultRepository obligationResults;
    private final PersonResultRepository personResults;

    public Ratio of(CalculationRun run, RateType rateType, TraceScope scope) {
        if (scope.type() != ScopeType.PERSON) {
            return rateResults.findByRunIdAndRateAndScopeTypeAndScopeKey(run.getId(), rateType, scope.type(), scope.key())
                    .map(rate -> new Ratio(rate.getNumerator(), rate.getDenominator()))
                    .orElseThrow(() -> ApiException.notFound("KPI not found."));
        }
        return rateType == RateType.OBLIGATION ? personObligations(run, scope.personId()) : personEmployee(run, scope.personId());
    }

    private Ratio personObligations(CalculationRun run, UUID personId) {
        List<ComplianceTotal> totals = obligationResults.totalsByStatus(run.getId(), null, null, personId);
        long total = totals.stream().mapToLong(ComplianceTotal::getTotal).sum();
        long overdue = totals.stream().filter(entry -> entry.getStatus() == ComplianceStatus.NON_COMPLIANT)
                .mapToLong(ComplianceTotal::getTotal).sum();
        return new Ratio(total - overdue, total);
    }

    private Ratio personEmployee(CalculationRun run, UUID personId) {
        List<StateCount> counts = personResults.countByState(run.getId(), null, null, personId);
        long applicable = counts.stream().filter(entry -> APPLICABLE_STATES.contains(entry.getState())).mapToLong(StateCount::getTotal).sum();
        long nonCompliant = counts.stream().filter(entry -> entry.getState() == PersonState.NON_COMPLIANT)
                .mapToLong(StateCount::getTotal).sum();
        return new Ratio(applicable - nonCompliant, applicable);
    }

    public record Ratio(long numerator, long denominator) {
    }
}
