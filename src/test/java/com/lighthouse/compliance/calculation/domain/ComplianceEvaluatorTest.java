package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ComplianceEvaluatorTest {

    private static final String EMAIL = "p@example.invalid";

    private static EvaluatedObligation evaluate(String course, LocalDate deadline, List<ResolvedActivity> activities) {
        CourseCatalog catalog = Courses.catalog();
        EvidenceIndex evidence = new EvidenceIndex(activities, catalog, Hr.REFERENCE);
        return new ComplianceEvaluator(ScenarioParameters.defaults(), catalog, evidence)
                .evaluate(new Obligation(EMAIL, course, ObligationKind.PIFOR, deadline, DeadlineSource.ENTRY_PLUS_DAYS));
    }

    private static ResolvedActivity completion(String grouping, LocalDate date) {
        return Courses.resolved(Courses.ifcam(grouping, EMAIL, null, date), EMAIL);
    }

    @Test
    void dueYesterdayIsNonCompliantAndNotCompleted() {
        EvaluatedObligation result = evaluate("C-SHORT", LocalDate.of(2026, 12, 9), List.of());

        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.NON_COMPLIANT);
        assertThat(result.trainingStatus()).isEqualTo(TrainingStatus.NOT_COMPLETED);
    }

    @Test
    void dueTodayIsAtRisk() {
        EvaluatedObligation result = evaluate("C-SHORT", LocalDate.of(2026, 12, 10), List.of());

        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.AT_RISK);
        assertThat(result.trainingStatus()).isEqualTo(TrainingStatus.NOT_STARTED);
    }

    @Test
    void shortCourseWindowIs15DaysInclusive() {
        assertThat(evaluate("C-SHORT", LocalDate.of(2026, 12, 25), List.of()).complianceStatus()).isEqualTo(ComplianceStatus.AT_RISK);
        assertThat(evaluate("C-SHORT", LocalDate.of(2026, 12, 26), List.of()).complianceStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(evaluate("C-SHORT", LocalDate.of(2026, 12, 26), List.of()).windowDays()).isEqualTo(15);
    }

    @Test
    void longCourseWindowIs30Days() {
        EvaluatedObligation atRisk = evaluate("C-LONG", LocalDate.of(2027, 1, 9), List.of());
        EvaluatedObligation compliant = evaluate("C-LONG", LocalDate.of(2027, 1, 10), List.of());

        assertThat(atRisk.complianceStatus()).isEqualTo(ComplianceStatus.AT_RISK);
        assertThat(atRisk.windowDays()).isEqualTo(30);
        assertThat(compliant.complianceStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
    }

    @Test
    void unknownDurationUsesTheShortWindow() {
        EvaluatedObligation result = evaluate("C-UNKNOWN", LocalDate.of(2026, 12, 20), List.of());

        assertThat(result.windowDays()).isEqualTo(15);
        assertThat(result.durationHours()).isEmpty();
    }

    @Test
    void completionOnOrBeforeTheReferenceDateIsCompliantEvenWhenLate() {
        LocalDate deadline = LocalDate.of(2026, 11, 1);

        EvaluatedObligation result = evaluate("C-SHORT", deadline, List.of(completion("G-SHORT", LocalDate.of(2026, 12, 10))));

        assertThat(result.trainingStatus()).isEqualTo(TrainingStatus.COMPLETED);
        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(result.completedLate()).isTrue();
        assertThat(result.evidenceDate()).contains(LocalDate.of(2026, 12, 10));
    }

    @Test
    void completionAfterTheReferenceDateIsIgnored() {
        EvaluatedObligation result = evaluate("C-SHORT", LocalDate.of(2026, 12, 20),
                List.of(completion("G-SHORT", LocalDate.of(2026, 12, 11))));

        assertThat(result.trainingStatus()).isEqualTo(TrainingStatus.NOT_STARTED);
        assertThat(result.evidenceDate()).isEmpty();
        assertThat(result.completedLate()).isFalse();
    }

    @Test
    void linkedInCompletionWithoutADateUsesTheActivityDate() {
        ActivityInput linkedIn = Courses.linkedIn("LI-1", EMAIL, true, null, LocalDate.of(2026, 10, 3), null);

        EvaluatedObligation result = evaluate("C-UNKNOWN", LocalDate.of(2026, 12, 20), List.of(Courses.resolved(linkedIn, EMAIL)));

        assertThat(result.evidenceDate()).contains(LocalDate.of(2026, 10, 3));
        assertThat(result.evidenceActivityId()).contains(linkedIn.id());
    }

    @Test
    void positiveHoursMeanInProgress() {
        ActivityInput linkedIn = Courses.linkedIn("LI-1", EMAIL, false, null, LocalDate.of(2026, 10, 3), BigDecimal.valueOf(0.5));

        EvaluatedObligation result = evaluate("C-UNKNOWN", LocalDate.of(2026, 12, 30), List.of(Courses.resolved(linkedIn, EMAIL)));

        assertThat(result.trainingStatus()).isEqualTo(TrainingStatus.IN_PROGRESS);
    }

    @Test
    void earliestCompletionAcrossActivitiesWins() {
        ResolvedActivity later = completion("G-SHORT", LocalDate.of(2026, 12, 1));
        ResolvedActivity earlier = completion("G-SHORT", LocalDate.of(2026, 11, 1));

        EvaluatedObligation result = evaluate("C-SHORT", LocalDate.of(2026, 12, 20), List.of(later, earlier));

        assertThat(result.evidenceDate()).contains(LocalDate.of(2026, 11, 1));
        assertThat(result.evidenceActivityId()).contains(earlier.activity().id());
    }

    private static EvaluatedObligation with(ComplianceStatus status) {
        Obligation obligation = new Obligation(EMAIL, "C", ObligationKind.PIFOR, LocalDate.of(2026, 12, 20), DeadlineSource.ENTRY_PLUS_DAYS);
        return new EvaluatedObligation(obligation, TrainingStatus.NOT_STARTED, status, Optional.empty(), Optional.empty(), 15,
                Optional.empty(), false);
    }

    private static ComplianceEvaluator evaluator() {
        CourseCatalog catalog = Courses.catalog();
        return new ComplianceEvaluator(ScenarioParameters.defaults(), catalog, new EvidenceIndex(List.of(), catalog, Hr.REFERENCE));
    }

    @Test
    void personStateFollowsThePrecedence() {
        PersonProfile supported = Hr.profile(Hr.active(EMAIL));
        PersonProfile unsupported = Hr.profile(Hr.active(EMAIL, "Business Unit", "Nowhere"));
        PersonProfile inactive = Hr.profile(Hr.active(EMAIL, "Is Active", "false"));
        ComplianceEvaluator evaluator = evaluator();

        assertThat(evaluator.personState(unsupported, List.of(with(ComplianceStatus.NON_COMPLIANT)))).isEqualTo(PersonState.NON_COMPLIANT);
        assertThat(evaluator.personState(unsupported, List.of(with(ComplianceStatus.AT_RISK)))).isEqualTo(PersonState.UNRESOLVED);
        assertThat(evaluator.personState(unsupported, List.of())).isEqualTo(PersonState.UNRESOLVED);
        assertThat(evaluator.personState(supported, List.of(with(ComplianceStatus.AT_RISK), with(ComplianceStatus.COMPLIANT))))
                .isEqualTo(PersonState.AT_RISK);
        assertThat(evaluator.personState(supported, List.of(with(ComplianceStatus.COMPLIANT)))).isEqualTo(PersonState.COMPLIANT);
        assertThat(evaluator.personState(supported, List.of())).isEqualTo(PersonState.NOT_APPLICABLE);
        assertThat(evaluator.personState(inactive, List.of(with(ComplianceStatus.NON_COMPLIANT)))).isEqualTo(PersonState.NOT_APPLICABLE);
    }
}
