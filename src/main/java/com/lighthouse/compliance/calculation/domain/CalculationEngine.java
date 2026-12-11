package com.lighthouse.compliance.calculation.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class CalculationEngine {

    public CalculationResult calculate(CalculationInputs inputs, ScenarioParameters parameters) {
        Population population = new PopulationBuilder(parameters.referenceDate(), inputs.supportedBusinessUnits())
                .build(inputs.hrRows(), inputs.movements());
        IdentityResolver identities = new IdentityResolver(population, inputs.contractHistory());
        List<ResolvedActivity> activities = inputs.activities().stream()
                .map(activity -> new ResolvedActivity(activity, identities.resolve(activity.sourceEmail()))).toList();
        Hierarchy hierarchy = new HierarchyBuilder().build(population);
        CourseCatalog catalog = new CourseCatalog(inputs.catalogueRows(), inputs.mappingRows());
        EvidenceIndex evidence = new EvidenceIndex(activities, catalog, parameters.referenceDate());
        List<PersonProfile> eligible = population.people().stream().filter(person -> person.active() && person.buSupported()).toList();
        PiforAssignment assignment = new PiforGroupResolver(parameters.roleRegexMode()).assign(eligible);
        ObligationPlan plan = new ObligationBuilder(catalog, PiforGroupCodes.of(inputs.piforGroupRows()), evidence)
                .build(eligible, assignment.groupByPerson());
        ComplianceEvaluator evaluator = new ComplianceEvaluator(parameters, catalog, evidence);
        List<EvaluatedObligation> obligations = plan.obligations().stream().map(evaluator::evaluate).toList();
        List<PersonOutcome> people = outcomes(population, hierarchy, assignment, obligations, evaluator);
        List<PersonOutcome> active = people.stream().filter(person -> person.profile().active()).toList();
        List<Rate> rates = new RateCalculator().calculate(active, obligations);
        List<ScopedKpi> kpis = kpis(new KpiCalculator(parameters, catalog, people, activities, obligations), active);
        return new CalculationResult(population, activities, people, obligations, rates, kpis,
                findings(population, hierarchy, assignment, plan));
    }

    private static List<PersonOutcome> outcomes(Population population, Hierarchy hierarchy, PiforAssignment assignment,
            List<EvaluatedObligation> obligations, ComplianceEvaluator evaluator) {
        Map<String, List<EvaluatedObligation>> byPerson = obligations.stream()
                .collect(Collectors.groupingBy(obligation -> obligation.obligation().personKey()));
        return population.people().stream().map(person -> {
            List<EvaluatedObligation> own = byPerson.getOrDefault(person.key(), List.of());
            return new PersonOutcome(person, hierarchy.managerOf(person.key()),
                    Optional.ofNullable(assignment.groupByPerson().get(person.key())), evaluator.personState(person, own), own.size(),
                    count(own, ComplianceStatus.NON_COMPLIANT), count(own, ComplianceStatus.AT_RISK),
                    count(own, ComplianceStatus.COMPLIANT));
        }).toList();
    }

    private static int count(List<EvaluatedObligation> obligations, ComplianceStatus status) {
        return (int) obligations.stream().filter(obligation -> obligation.complianceStatus() == status).count();
    }

    private static List<ScopedKpi> kpis(KpiCalculator calculator, List<PersonOutcome> active) {
        List<ScopedKpi> kpis = new ArrayList<>();
        add(kpis, ScopeType.COMPANY, "ALL", calculator.calculate(KpiFilter.none()));
        new TreeSet<>(active.stream().map(person -> person.profile().businessUnitBucket()).toList())
                .forEach(bucket -> add(kpis, ScopeType.BU, bucket, calculator.calculate(KpiFilter.businessUnit(bucket))));
        new TreeSet<>(active.stream().map(person -> person.profile().category()).toList())
                .forEach(category -> add(kpis, ScopeType.CATEGORY, category, calculator.calculate(KpiFilter.category(category))));
        return kpis;
    }

    private static void add(List<ScopedKpi> kpis, ScopeType scopeType, String scopeKey, List<KpiValue> values) {
        values.forEach(value -> kpis.add(new ScopedKpi(scopeType, scopeKey, value)));
    }

    private static List<Finding> findings(Population population, Hierarchy hierarchy, PiforAssignment assignment,
            ObligationPlan plan) {
        List<Finding> findings = new ArrayList<>(population.findings());
        findings.addAll(hierarchy.findings());
        findings.addAll(assignment.findings());
        findings.addAll(plan.findings());
        return findings;
    }
}
