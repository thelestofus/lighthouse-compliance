package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CourseDurationRuleTest {

    private static final String EMAIL = "p@example.invalid";
    private static final LocalDate DEADLINE = Hr.REFERENCE.plusDays(21);

    private static EvaluatedObligation evaluate(Optional<BigDecimal> duration) {
        CourseCatalog catalog = new CourseCatalog(List.of(), List.of(), List.of(new CourseInput("C-APP", "P", "PC", duration)));
        EvidenceIndex evidence = new EvidenceIndex(List.of(), catalog, Hr.REFERENCE);
        return new ComplianceEvaluator(ScenarioParameters.defaults(), catalog, evidence)
                .evaluate(new Obligation(EMAIL, "C-APP", ObligationKind.MANDATORY, DEADLINE, DeadlineSource.ASSIGNMENT_TARGET_DATE));
    }

    @Test
    void exactlyTheShortCourseLimitIsCompliantWithTheShortWindow() {
        EvaluatedObligation result = evaluate(Optional.of(new BigDecimal("20.0")));

        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(result.windowDays()).isEqualTo(15);
    }

    @Test
    void aboveTheShortCourseLimitIsAtRiskWithTheLongWindow() {
        EvaluatedObligation result = evaluate(Optional.of(new BigDecimal("20.01")));

        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.AT_RISK);
        assertThat(result.windowDays()).isEqualTo(30);
    }

    @Test
    void aMissingDurationIsCompliantWithTheShortWindow() {
        EvaluatedObligation result = evaluate(Optional.empty());

        assertThat(result.complianceStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(result.windowDays()).isEqualTo(15);
    }

    @Test
    void aProjectedDurationOverridesTheCatalogueAndAMissingOneRemovesIt() {
        List<Map<String, String>> rows = List.of(Hr.row("CourseID", "C1", "Provider", "P", "ProviderContentID", "PC", "DurationHours", "2"));

        assertThat(new CourseCatalog(rows, List.of(), List.of()).durationHours("C1")).contains(new BigDecimal("2"));
        assertThat(new CourseCatalog(rows, List.of(), List.of(new CourseInput("C1", "P", "PC", Optional.of(new BigDecimal("25")))))
                .durationHours("C1")).contains(new BigDecimal("25"));
        assertThat(new CourseCatalog(rows, List.of(), List.of(new CourseInput("C1", "P", "PC", Optional.empty()))).durationHours("C1"))
                .isEmpty();
    }
}
