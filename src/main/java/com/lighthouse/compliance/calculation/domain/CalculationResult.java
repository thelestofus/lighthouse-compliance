package com.lighthouse.compliance.calculation.domain;

import java.util.List;

public record CalculationResult(
        Population population,
        List<ResolvedActivity> activities,
        List<PersonOutcome> people,
        List<EvaluatedObligation> obligations,
        List<Rate> rates,
        List<ScopedKpi> kpis,
        List<Finding> findings,
        List<CourseCompletion> completions) {

    public List<PersonOutcome> activePeople() {
        return people.stream().filter(person -> person.profile().active()).toList();
    }
}
