package com.lighthouse.compliance.calculation.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class KpiCalculator {

    private final ScenarioParameters parameters;
    private final CourseCatalog catalog;
    private final List<PersonOutcome> people;
    private final List<ResolvedActivity> activities;
    private final List<EvaluatedObligation> obligations;
    private final List<RequestInput> requests;
    private final RateCalculator rateCalculator = new RateCalculator();

    public KpiCalculator(ScenarioParameters parameters, CourseCatalog catalog, List<PersonOutcome> people,
            List<ResolvedActivity> activities, List<EvaluatedObligation> obligations,
            List<RequestInput> requests) {
        this.parameters = parameters;
        this.catalog = catalog;
        this.people = people;
        this.activities = activities;
        this.obligations = obligations;
        this.requests = requests;
    }

    public List<KpiValue> calculate(KpiFilter filter) {
        List<PersonOutcome> scope = people.stream().filter(filter::accepts).toList();
        Set<String> scopeKeys = scope.stream().map(person -> person.profile().key()).collect(Collectors.toSet());
        List<KpiValue> values = new ArrayList<>(new ActivityKpis(catalog, recordsIn(scopeKeys), scope.size()).values());
        List<Rate> rates = rateCalculator.calculate(scope, obligations.stream()
                .filter(obligation -> scopeKeys.contains(obligation.obligation().personKey())).toList());
        values.add(complianceRate(rates));
        values.add(complianceByBusinessUnit(rates));
        values.addAll(new RequestKpis(requestsIn(scopeKeys), activities).values());
        return values;
    }

    private List<ResolvedActivity> recordsIn(Set<String> scopeKeys) {
        Predicate<ResolvedActivity> inScope = record -> record.identity().personKey().map(scopeKeys::contains).orElse(false);
        return activities.stream().filter(inScope).filter(this::insideReportingInterval).toList();
    }

    private List<RequestInput> requestsIn(Set<String> scopeKeys) {
        return requests.stream()
                .filter(request -> request.personKey().map(scopeKeys::contains).orElse(false))
                .filter(request -> !request.requestDate().isBefore(parameters.reportingStart())
                        && !request.requestDate().isAfter(parameters.reportingEnd()))
                .toList();
    }

    private boolean insideReportingInterval(ResolvedActivity record) {
        return Optional.ofNullable(record.activity().activityDate())
                .map(date -> !date.isBefore(parameters.reportingStart()) && !date.isAfter(parameters.reportingEnd()))
                .orElse(false);
    }

    private static KpiValue complianceRate(List<Rate> rates) {
        Map<String, Object> detail = new LinkedHashMap<>();
        Rate obligation = company(rates, RateType.OBLIGATION);
        detail.put("obligation", obligation.asDetail());
        detail.put("employee", company(rates, RateType.EMPLOYEE).asDetail());
        Map<String, Object> training = new LinkedHashMap<>();
        rates.stream().filter(rate -> rate.type() == RateType.TRAINING).forEach(rate -> training.put(rate.scopeKey(), rate.asDetail()));
        detail.put("training", training);
        return new KpiValue(KpiNames.COMPLIANCE_RATE, obligation.percentage(), detail);
    }

    private static KpiValue complianceByBusinessUnit(List<Rate> rates) {
        Map<String, Map<String, Object>> byBusinessUnit = new TreeMap<>();
        rates.stream().filter(rate -> rate.scopeType() == ScopeType.BU).forEach(rate -> byBusinessUnit
                .computeIfAbsent(rate.scopeKey(), key -> new LinkedHashMap<>())
                .put(rate.type().name().toLowerCase(Locale.ROOT), rate.asDetail()));
        return new KpiValue(KpiNames.COMPLIANCE_BY_BU, Optional.empty(), new LinkedHashMap<>(byBusinessUnit));
    }

    private static Rate company(List<Rate> rates, RateType type) {
        return rates.stream().filter(rate -> rate.scopeType() == ScopeType.COMPANY && rate.type() == type).findFirst().orElseThrow();
    }
}
