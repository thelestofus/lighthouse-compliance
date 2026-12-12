package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CertificationRenewalTest {

    private static final String EMAIL = "p@example.invalid";
    private static final int WARNING_DAYS = 60;
    private static final LocalDate EXPIRY = LocalDate.of(2027, 6, 30);
    private static final LocalDate VALIDATED_ON = LocalDate.of(2027, 3, 15);
    private static final LocalDate RENEWAL_EXPIRY = LocalDate.of(2029, 6, 30);

    private static CertificationInput old() {
        return new CertificationInput("OLD", EMAIL, true, "VALIDATED", EXPIRY, null, null);
    }

    private static CertificationInput renewal(boolean relevant, String state, LocalDate validatedOn) {
        return new CertificationInput("NEW", EMAIL, relevant, state, RENEWAL_EXPIRY, "OLD", validatedOn);
    }

    private static Map<String, ComplianceStatus> statuses(LocalDate reference, CertificationInput... certifications) {
        CalculationInputs inputs = new CalculationInputs(List.of(Hr.active(EMAIL)), List.of(), List.of(), Hr.BUS, Courses.GROUPS,
                Courses.CATALOGUE, Courses.MAPPING, List.of(), List.of(), List.of(), List.of(certifications), List.of());
        ScenarioParameters defaults = ScenarioParameters.defaults();
        ScenarioParameters parameters = new ScenarioParameters(reference, defaults.reportingStart(), defaults.reportingEnd(),
                defaults.shortCourseMaxHours(), defaults.trainingWarningDaysShort(), defaults.trainingWarningDaysLong(), WARNING_DAYS,
                defaults.roleRegexMode(), defaults.currency());
        return new CalculationEngine().calculate(inputs, parameters).obligations().stream()
                .filter(item -> item.obligation().kind() == ObligationKind.CERTIFICATION)
                .collect(Collectors.toMap(item -> item.obligation().courseId(), EvaluatedObligation::complianceStatus));
    }

    @Test
    void oldCertificationIsCompliantBeforeTheWarningWindow() {
        assertThat(statuses(EXPIRY.minusDays(WARNING_DAYS + 1), old())).isEqualTo(Map.of("OLD", ComplianceStatus.COMPLIANT));
    }

    @Test
    void oldCertificationIsAtRiskAtTheStartOfTheWarningWindow() {
        assertThat(statuses(EXPIRY.minusDays(WARNING_DAYS), old())).isEqualTo(Map.of("OLD", ComplianceStatus.AT_RISK));
    }

    @Test
    void oldCertificationIsAtRiskOnTheExpirationDate() {
        assertThat(statuses(EXPIRY, old())).isEqualTo(Map.of("OLD", ComplianceStatus.AT_RISK));
    }

    @Test
    void oldCertificationIsNonCompliantTheDayAfterExpiration() {
        assertThat(statuses(EXPIRY.plusDays(1), old())).isEqualTo(Map.of("OLD", ComplianceStatus.NON_COMPLIANT));
    }

    @Test
    void pendingRejectedOrIrrelevantRenewalKeepsThePreviousObligation() {
        LocalDate reference = EXPIRY.plusDays(1);

        assertThat(statuses(reference, old(), renewal(true, "PENDING", VALIDATED_ON)))
                .isEqualTo(Map.of("OLD", ComplianceStatus.NON_COMPLIANT));
        assertThat(statuses(reference, old(), renewal(true, "REJECTED", VALIDATED_ON)))
                .isEqualTo(Map.of("OLD", ComplianceStatus.NON_COMPLIANT));
        assertThat(statuses(reference, old(), renewal(false, "VALIDATED", VALIDATED_ON)))
                .isEqualTo(Map.of("OLD", ComplianceStatus.NON_COMPLIANT));
    }

    @Test
    void renewalValidatedAfterTheReferenceDateIsNotYetAnObligation() {
        assertThat(statuses(VALIDATED_ON.minusDays(1), old(), renewal(true, "VALIDATED", VALIDATED_ON)))
                .isEqualTo(Map.of("OLD", ComplianceStatus.COMPLIANT));
    }

    @Test
    void renewalReplacesThePreviousObligationFromItsValidationDate() {
        Map<String, ComplianceStatus> expected = Map.of("NEW", ComplianceStatus.COMPLIANT);

        assertThat(statuses(VALIDATED_ON, old(), renewal(true, "VALIDATED", VALIDATED_ON))).isEqualTo(expected);
        assertThat(statuses(VALIDATED_ON.plusDays(1), old(), renewal(true, "VALIDATED", VALIDATED_ON))).isEqualTo(expected);
    }

    @Test
    void expiredStateRenewalAlsoReplacesThePreviousObligation() {
        assertThat(statuses(VALIDATED_ON, old(), renewal(true, "EXPIRED", VALIDATED_ON)).keySet()).containsExactly("NEW");
    }

    @Test
    void renewalWithoutValidationDateReplacesThePreviousObligationAtAnyReferenceDate() {
        CertificationInput imported = renewal(true, "VALIDATED", null);

        assertThat(statuses(LocalDate.of(2026, 1, 10), old(), imported).keySet()).containsExactly("NEW");
        assertThat(statuses(LocalDate.of(2028, 1, 10), old(), imported).keySet()).containsExactly("NEW");
    }

    @Test
    void recalculatingWithAnEarlierReferenceDateReproducesTheOldObligation() {
        CertificationInput renewal = renewal(true, "VALIDATED", VALIDATED_ON);

        assertThat(statuses(VALIDATED_ON.plusDays(1), old(), renewal).keySet()).containsExactly("NEW");
        assertThat(statuses(VALIDATED_ON.minusDays(1), old(), renewal).keySet()).containsExactly("OLD");
    }
}
