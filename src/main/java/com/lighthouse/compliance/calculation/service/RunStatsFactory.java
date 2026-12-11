package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.CalculationResult;
import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonOutcome;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.Rate;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.dto.CalculationViews.ObligationCounts;
import com.lighthouse.compliance.calculation.dto.CalculationViews.PersonCounts;
import com.lighthouse.compliance.calculation.dto.CalculationViews.PopulationCounts;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RateView;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunRates;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunStats;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

final class RunStatsFactory {

    private RunStatsFactory() {
    }

    static RunStats of(CalculationResult result) {
        List<PersonOutcome> active = result.activePeople();
        return new RunStats(new PopulationCounts(result.people().size(), active.size()),
                new ObligationCounts(result.obligations().size(), counts(ComplianceStatus.values(), result.obligations(),
                        obligation -> obligation.complianceStatus().name())),
                new PersonCounts(counts(PersonState.values(), active, person -> person.state().name())),
                new RunRates(companyRate(result.rates(), RateType.OBLIGATION), companyRate(result.rates(), RateType.EMPLOYEE)));
    }

    private static <T> Map<String, Integer> counts(Enum<?>[] values, List<T> items, Function<T, String> nameOf) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Arrays.stream(values).forEach(value -> counts.put(value.name(), 0));
        items.forEach(item -> counts.merge(nameOf.apply(item), 1, Integer::sum));
        return counts;
    }

    private static RateView companyRate(List<Rate> rates, RateType type) {
        Predicate<Rate> matches = rate -> rate.scopeType() == ScopeType.COMPANY && rate.type() == type;
        Rate rate = rates.stream().filter(matches).findFirst().orElseThrow();
        return new RateView(rate.numerator(), rate.denominator(), rate.percentage().orElse(null));
    }
}
