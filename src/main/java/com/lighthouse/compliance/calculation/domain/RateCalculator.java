package com.lighthouse.compliance.calculation.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class RateCalculator {

    public List<Rate> calculate(List<PersonOutcome> activePeople, List<EvaluatedObligation> obligations) {
        Map<String, PersonOutcome> peopleByKey = activePeople.stream()
                .collect(Collectors.toMap(person -> person.profile().key(), Function.identity()));
        List<Rate> rates = new ArrayList<>();
        rates.addAll(companyAndGroups(activePeople, obligations, peopleByKey));
        rates.addAll(trainingRates(obligations));
        return rates;
    }

    private List<Rate> companyAndGroups(List<PersonOutcome> people, List<EvaluatedObligation> obligations,
            Map<String, PersonOutcome> peopleByKey) {
        List<Rate> rates = new ArrayList<>();
        rates.addAll(scoped(ScopeType.COMPANY, Set.of("ALL"), person -> "ALL", people, obligations, peopleByKey));
        Set<String> buckets = new TreeSet<>(Set.of(BusinessUnits.UNKNOWN));
        people.forEach(person -> buckets.add(person.profile().businessUnitBucket()));
        rates.addAll(scoped(ScopeType.BU, buckets, person -> person.profile().businessUnitBucket(), people, obligations, peopleByKey));
        Set<String> categories = people.stream().map(person -> person.profile().category()).collect(Collectors.toCollection(TreeSet::new));
        rates.addAll(scoped(ScopeType.CATEGORY, categories, person -> person.profile().category(), people, obligations, peopleByKey));
        return rates;
    }

    private List<Rate> scoped(ScopeType scopeType, Set<String> keys, Function<PersonOutcome, String> scopeOf,
            List<PersonOutcome> people, List<EvaluatedObligation> obligations, Map<String, PersonOutcome> peopleByKey) {
        List<Rate> rates = new ArrayList<>();
        for (String key : keys) {
            List<PersonOutcome> scopePeople = people.stream().filter(person -> scopeOf.apply(person).equals(key)).toList();
            List<EvaluatedObligation> scopeObligations = obligations.stream()
                    .filter(obligation -> scopeOf.apply(peopleByKey.get(obligation.obligation().personKey())).equals(key)).toList();
            rates.add(obligationRate(scopeType, key, scopeObligations));
            rates.add(employeeRate(scopeType, key, scopePeople));
        }
        return rates;
    }

    private static Rate obligationRate(ScopeType scopeType, String key, List<EvaluatedObligation> obligations) {
        long conforming = obligations.stream().filter(obligation -> obligation.complianceStatus() != ComplianceStatus.NON_COMPLIANT).count();
        return new Rate(RateType.OBLIGATION, scopeType, key, conforming, obligations.size());
    }

    private static Rate employeeRate(ScopeType scopeType, String key, List<PersonOutcome> people) {
        long applicable = people.stream().filter(person -> isApplicable(person.state())).count();
        long conforming = people.stream().filter(person -> isApplicable(person.state()) && person.state() != PersonState.NON_COMPLIANT).count();
        return new Rate(RateType.EMPLOYEE, scopeType, key, conforming, applicable);
    }

    private static List<Rate> trainingRates(List<EvaluatedObligation> obligations) {
        Map<String, List<EvaluatedObligation>> byCourse = obligations.stream()
                .filter(obligation -> obligation.obligation().kind() != ObligationKind.CERTIFICATION)
                .collect(Collectors.groupingBy(obligation -> obligation.obligation().courseId(), TreeMap::new, Collectors.toList()));
        return byCourse.entrySet().stream()
                .map(entry -> new Rate(RateType.TRAINING, ScopeType.COURSE, entry.getKey(), entry.getValue().stream()
                        .filter(obligation -> obligation.complianceStatus() != ComplianceStatus.NON_COMPLIANT).count(),
                        entry.getValue().size()))
                .toList();
    }

    private static boolean isApplicable(PersonState state) {
        return state == PersonState.NON_COMPLIANT || state == PersonState.AT_RISK || state == PersonState.COMPLIANT;
    }
}
