package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.time.LocalDate;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EngineAdditionsTest {

    private static final String EMAIL = "p@example.invalid";

    private static CalculationResult calculate(List<AssignmentInput> assignments, List<CertificationInput> certifications,
            List<RequestInput> requests, List<ActivityInput> activities) {
        CalculationInputs inputs = new CalculationInputs(List.of(Hr.active(EMAIL, "Entry Date", "2026-11-01")), List.of(), List.of(),
                Hr.BUS, Courses.GROUPS, Courses.CATALOGUE, Courses.MAPPING, List.of(), activities, assignments, certifications, requests);
        return new CalculationEngine().calculate(inputs, ScenarioParameters.defaults());
    }

    private static CertificationInput certification(String id, String expiration, String state, String renews) {
        return new CertificationInput(id, EMAIL, true, state, LocalDate.parse(expiration), renews, null);
    }

    private static Obligation obligation(CalculationResult result, String courseId) {
        return result.obligations().stream().map(EvaluatedObligation::obligation)
                .filter(obligation -> obligation.courseId().equals(courseId)).findFirst().orElseThrow();
    }

    private static ComplianceStatus status(CalculationResult result, String courseId) {
        return result.obligations().stream().filter(item -> item.obligation().courseId().equals(courseId)).findFirst()
                .orElseThrow().complianceStatus();
    }

    @Test
    void mandatoryAssignmentMergesIntoPiforObligationWithTheEarliestDeadline() {
        AssignmentInput assignment = new AssignmentInput(EMAIL, "C-SHORT", true, LocalDate.of(2026, 11, 20));

        CalculationResult result = calculate(List.of(assignment), List.of(), List.of(), List.of());

        assertThat(obligation(result, "C-SHORT")).isEqualTo(new Obligation(EMAIL, "C-SHORT", ObligationKind.PIFOR_AND_MANDATORY,
                LocalDate.of(2026, 11, 20), DeadlineSource.ASSIGNMENT_TARGET_DATE));
    }

    @Test
    void mandatoryAssignmentForAnotherCourseIsItsOwnObligationAndRecommendedIsIgnored() {
        AssignmentInput mandatory = new AssignmentInput(EMAIL, "C-PS", true, LocalDate.of(2026, 12, 31));
        AssignmentInput recommended = new AssignmentInput(EMAIL, "C-UNKNOWN", false, LocalDate.of(2026, 12, 31));

        CalculationResult result = calculate(List.of(mandatory, recommended), List.of(), List.of(), List.of());

        assertThat(obligation(result, "C-PS").kind()).isEqualTo(ObligationKind.MANDATORY);
        assertThat(result.obligations()).noneMatch(item -> item.obligation().courseId().equals("C-UNKNOWN"));
    }

    @Test
    void certificationStatusFollowsTheWarningWindowInclusively() {
        List<CertificationInput> certifications = List.of(
                certification("EXPIRED", "2026-12-09", "VALIDATED", null),
                certification("EDGE", "2027-02-08", "VALIDATED", null),
                certification("OUTSIDE", "2027-02-09", "VALIDATED", null));

        CalculationResult result = calculate(List.of(), certifications, List.of(), List.of());

        assertThat(status(result, "EXPIRED")).isEqualTo(ComplianceStatus.NON_COMPLIANT);
        assertThat(status(result, "EDGE")).isEqualTo(ComplianceStatus.AT_RISK);
        assertThat(status(result, "OUTSIDE")).isEqualTo(ComplianceStatus.COMPLIANT);
    }

    @Test
    void validatedRenewalReplacesThePreviousCertificationButAPendingOneDoesNot() {
        List<CertificationInput> validatedRenewal = List.of(
                certification("OLD", "2026-12-01", "EXPIRED", null), certification("NEW", "2028-01-01", "VALIDATED", "OLD"));
        List<CertificationInput> pendingRenewal = List.of(
                certification("OLD", "2026-12-01", "EXPIRED", null), certification("NEW", "2028-01-01", "PENDING", "OLD"));

        CalculationResult renewed = calculate(List.of(), validatedRenewal, List.of(), List.of());
        CalculationResult pending = calculate(List.of(), pendingRenewal, List.of(), List.of());

        assertThat(renewed.obligations()).extracting(item -> item.obligation().courseId()).doesNotContain("OLD").contains("NEW");
        assertThat(status(pending, "OLD")).isEqualTo(ComplianceStatus.NON_COMPLIANT);
        assertThat(pending.obligations()).extracting(item -> item.obligation().courseId()).doesNotContain("NEW");
    }

    @Test
    void notRoleRelevantCertificationsAreNotObligations() {
        CertificationInput irrelevant = new CertificationInput("X", EMAIL, false, "VALIDATED", LocalDate.of(2027, 1, 1), null, null);

        CalculationResult result = calculate(List.of(), List.of(irrelevant), List.of(), List.of());

        assertThat(result.obligations()).extracting(item -> item.obligation().courseId()).doesNotContain("X");
    }

    @Test
    void requestKpisCountRequestsAndImplementedApprovedOnes() {
        LocalDate date = LocalDate.of(2026, 3, 1);
        List<RequestInput> requests = List.of(
                new RequestInput("R1", Optional.of(EMAIL), date, "APPROVED"),
                new RequestInput("R2", Optional.of(EMAIL), date, "APPROVED"),
                new RequestInput("R3", Optional.of(EMAIL), date, "REJECTED"));
        ActivityInput linked = new ActivityInput(UUID.randomUUID(),
                ActivityProvider.SUPPLEMENTARY, EMAIL, "x", null, null, null, true,
                date, null, null, date, "R1");

        CalculationResult result = calculate(List.of(), List.of(), requests, List.of(linked));

        Map<String, KpiValue> kpis = new HashMap<>();
        result.kpis().stream().filter(scoped -> scoped.scopeType() == ScopeType.COMPANY).map(ScopedKpi::kpi)
                .forEach(value -> kpis.put(value.name(), value));
        assertThat(kpis.get(KpiNames.TRAINING_REQUESTS).value()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("3"));
        assertThat(kpis.get(KpiNames.IMPLEMENTED_TRAININGS).value()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("1"));
        assertThat(kpis.get(KpiNames.IMPLEMENTATION_RATE).value()).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("50"));
    }
}
