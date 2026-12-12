package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class KpiCalculatorTest {

    private static final LocalDate IN_RANGE = LocalDate.of(2026, 10, 3);

    private static KpiValue kpi(List<KpiValue> values, String name) {
        return values.stream().filter(value -> value.name().equals(name)).findFirst().orElseThrow();
    }

    private static List<KpiValue> calculate(KpiFilter filter, List<PersonOutcome> people, List<ResolvedActivity> activities) {
        return new KpiCalculator(ScenarioParameters.defaults(), Courses.catalog(), people, activities, List.of(), List.of()).calculate(filter);
    }

    @Test
    void averageHoursDivideByActivePeopleIncludingThoseWithoutActivity() {
        List<PersonOutcome> people = List.of(
                Outcomes.person("a@example.invalid", "CACIB", PersonState.COMPLIANT),
                Outcomes.person("b@example.invalid", "CACIB", PersonState.COMPLIANT),
                Outcomes.person("c@example.invalid", "CACIB", PersonState.COMPLIANT),
                Outcomes.person("d@example.invalid", "CACIB", PersonState.COMPLIANT));
        List<ResolvedActivity> activities = List.of(
                Courses.resolved(Courses.linkedIn("LI-1", "a@example.invalid", true, IN_RANGE, IN_RANGE, new BigDecimal("3")), "a@example.invalid"),
                Courses.resolved(Courses.linkedIn("LI-2", "b@example.invalid", false, null, IN_RANGE, new BigDecimal("1")), "b@example.invalid"),
                Courses.resolved(Courses.linkedIn("LI-3", "b@example.invalid", false, null, IN_RANGE, null), "b@example.invalid"));

        List<KpiValue> values = calculate(KpiFilter.none(), people, activities);

        assertThat(kpi(values, KpiNames.TOTAL_TRAINING_HOURS).value()).contains(new BigDecimal("4"));
        assertThat(kpi(values, KpiNames.TOTAL_TRAINING_HOURS).detail()).containsEntry("recordsWithoutHours", 1L);
        assertThat(kpi(values, KpiNames.AVERAGE_TRAINING_HOURS).value().orElseThrow()).isEqualByComparingTo("1");
        assertThat(kpi(values, KpiNames.TRAINING_STATUS).detail())
                .containsEntry("completed", 1L).containsEntry("inProgress", 1L).containsEntry("notStarted", 1L);
        assertThat(kpi(values, KpiNames.DISTINCT_COURSES).value()).contains(BigDecimal.valueOf(3));
        assertThat(kpi(values, KpiNames.INDIVIDUAL_PARTICIPATIONS).value()).contains(BigDecimal.valueOf(3));
    }

    @Test
    void recordsOutsideTheIntervalOrFromUnresolvedPeopleAreExcluded() {
        List<PersonOutcome> people = List.of(Outcomes.person("a@example.invalid", "CACIB", PersonState.COMPLIANT));
        ActivityInput outside = Courses.linkedIn("LI-1", "a@example.invalid", true, IN_RANGE, LocalDate.of(2025, 12, 31), BigDecimal.ONE);
        ActivityInput noDate = Courses.linkedIn("LI-2", "a@example.invalid", true, IN_RANGE, null, BigDecimal.ONE);
        ActivityInput stranger = Courses.linkedIn("LI-3", "x@example.invalid", true, IN_RANGE, IN_RANGE, BigDecimal.ONE);
        List<ResolvedActivity> activities = List.of(Courses.resolved(outside, "a@example.invalid"),
                Courses.resolved(noDate, "a@example.invalid"), new ResolvedActivity(stranger, Identity.UNRESOLVED));

        List<KpiValue> values = calculate(KpiFilter.none(), people, activities);

        assertThat(kpi(values, KpiNames.TRAINING_STATUS).value()).contains(BigDecimal.ZERO);
        assertThat(kpi(values, KpiNames.AVERAGE_TRAINING_HOURS).value().orElseThrow()).isEqualByComparingTo("0");
    }

    @Test
    void filterScopesPeopleAndAveragesAreEmptyWithoutPeople() {
        List<PersonOutcome> people = List.of(Outcomes.person("a@example.invalid", "CACIB", PersonState.COMPLIANT),
                Outcomes.person("b@example.invalid", "AZQORE", PersonState.COMPLIANT));
        List<ResolvedActivity> activities = List.of(
                Courses.resolved(Courses.linkedIn("LI-1", "a@example.invalid", true, IN_RANGE, IN_RANGE, new BigDecimal("2")), "a@example.invalid"));

        assertThat(kpi(calculate(KpiFilter.businessUnit("AZQORE"), people, activities), KpiNames.TOTAL_TRAINING_HOURS).value())
                .contains(BigDecimal.ZERO);
        assertThat(kpi(calculate(KpiFilter.person("a@example.invalid"), people, activities), KpiNames.AVERAGE_TRAINING_HOURS).value().orElseThrow())
                .isEqualByComparingTo("2");
        assertThat(kpi(calculate(KpiFilter.businessUnit("Nowhere"), people, activities), KpiNames.AVERAGE_TRAINING_HOURS).value())
                .isEqualTo(Optional.empty());
    }

    @Test
    void requestKpisAreZeroWithoutRequestsAndTheRateIsEmpty() {
        List<KpiValue> values = calculate(KpiFilter.none(), List.of(), List.of());

        assertThat(kpi(values, KpiNames.TRAINING_REQUESTS).value().orElseThrow()).isEqualByComparingTo("0");
        assertThat(kpi(values, KpiNames.IMPLEMENTED_TRAININGS).value().orElseThrow()).isEqualByComparingTo("0");
        assertThat(kpi(values, KpiNames.IMPLEMENTATION_RATE).value()).isEmpty();
    }

    @Test
    void complianceRateAndByBusinessUnitUseTheRates() {
        List<PersonOutcome> people = List.of(Outcomes.person("a@example.invalid", "CACIB", PersonState.NON_COMPLIANT));
        KpiCalculator calculator = new KpiCalculator(ScenarioParameters.defaults(), Courses.catalog(), people, List.of(),
                List.of(Outcomes.obligation("a@example.invalid", "C1", ComplianceStatus.NON_COMPLIANT)), List.of());

        List<KpiValue> values = calculator.calculate(KpiFilter.none());

        assertThat(kpi(values, KpiNames.COMPLIANCE_RATE).value().orElseThrow()).isEqualByComparingTo("0");
        assertThat(kpi(values, KpiNames.COMPLIANCE_BY_BU).detail()).containsKeys("CACIB", "Unknown");
    }
}
