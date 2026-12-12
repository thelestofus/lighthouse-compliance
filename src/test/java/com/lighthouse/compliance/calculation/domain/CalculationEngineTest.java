package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CalculationEngineTest {

    private static CalculationInputs inputs(List<Map<String, String>> hr, List<ActivityInput> activities) {
        return new CalculationInputs(hr, List.of(), List.of(), Hr.BUS, Courses.GROUPS, Courses.CATALOGUE, Courses.MAPPING, List.of(), activities,
                List.of(), List.of(), List.of());
    }

    @Test
    void runsEveryStepOverSyntheticData() {
        Map<String, String> ana = Hr.active("ana@example.invalid", "Entry Date", "2026-11-01", "Manager Email", "boss@example.invalid");
        Map<String, String> boss = Hr.active("boss@example.invalid", "Entry Date", "2026-01-01");
        Map<String, String> ghost = Hr.active("ghost@example.invalid", "Is Active", "false");
        ActivityInput completion = Courses.ifcam("G-SHORT", "Ana@example.invalid", null, LocalDate.of(2026, 11, 20));
        ActivityInput stranger = Courses.ifcam("G-SHORT", "nobody@example.invalid", null, null);

        CalculationResult result = new CalculationEngine().calculate(inputs(List.of(ana, boss, ghost), List.of(completion, stranger)),
                ScenarioParameters.defaults());

        assertThat(result.people()).hasSize(3);
        assertThat(result.activePeople()).hasSize(2);
        assertThat(result.obligations()).hasSize(4);
        assertThat(result.activities()).extracting(resolved -> resolved.identity().status())
                .containsExactly(ResolutionStatus.RESOLVED, ResolutionStatus.UNRESOLVED);
        PersonOutcome anaOutcome = result.people().get(0);
        assertThat(anaOutcome.managerKey()).contains("boss@example.invalid");
        assertThat(anaOutcome.piforGroup()).contains("Operational CACIB");
        assertThat(anaOutcome.obligations()).isEqualTo(2);
        assertThat(anaOutcome.nonCompliant()).isZero();
        assertThat(anaOutcome.atRisk()).isEqualTo(1);
        assertThat(anaOutcome.compliant()).isEqualTo(1);
        assertThat(anaOutcome.state()).isEqualTo(PersonState.AT_RISK);
        assertThat(result.people().get(1).state()).isEqualTo(PersonState.NON_COMPLIANT);
        assertThat(result.people().get(2).state()).isEqualTo(PersonState.NOT_APPLICABLE);
        assertThat(result.kpis()).extracting(ScopedKpi::scopeType).contains(ScopeType.COMPANY, ScopeType.BU, ScopeType.CATEGORY);
        assertThat(result.findings()).extracting(Finding::code).contains(FindingCode.PIFOR_CODE_UNMAPPED);
    }

    @Test
    void calculationIsAPureFunctionOfInputsAndParameters() {
        CalculationInputs inputs = inputs(List.of(Hr.active("ana@example.invalid")), List.of());
        ScenarioParameters later = new ScenarioParameters(LocalDate.of(2027, 6, 1), LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 6, 1), 20, 15, 30, 60, RoleRegexMode.CONTAINS, "EUR");

        CalculationResult first = new CalculationEngine().calculate(inputs, ScenarioParameters.defaults());
        CalculationResult again = new CalculationEngine().calculate(inputs, ScenarioParameters.defaults());
        CalculationResult shifted = new CalculationEngine().calculate(inputs, later);

        assertThat(again.obligations()).isEqualTo(first.obligations());
        assertThat(again.rates()).isEqualTo(first.rates());
        assertThat(first.obligations()).extracting(EvaluatedObligation::complianceStatus).containsOnly(ComplianceStatus.NON_COMPLIANT);
        assertThat(shifted.obligations()).extracting(EvaluatedObligation::complianceStatus).containsOnly(ComplianceStatus.NON_COMPLIANT);
        assertThat(Set.copyOf(shifted.people().stream().map(PersonOutcome::state).toList())).containsExactly(PersonState.NON_COMPLIANT);
    }
}
