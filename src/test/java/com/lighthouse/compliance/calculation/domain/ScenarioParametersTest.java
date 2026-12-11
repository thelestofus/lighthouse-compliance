package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ScenarioParametersTest {

    private static ScenarioParameters with(LocalDate start, LocalDate end, int shortHours, int shortDays, int longDays, int certDays) {
        return new ScenarioParameters(LocalDate.of(2026, 12, 10), start, end, shortHours, shortDays, longDays, certDays,
                RoleRegexMode.CONTAINS, "EUR");
    }

    @Test
    void defaultsMatchTheInitialParametersAndAreValid() {
        ScenarioParameters defaults = ScenarioParameters.defaults();

        assertThat(defaults.validated()).isSameAs(defaults);
        assertThat(defaults.referenceDate()).isEqualTo("2026-12-10");
        assertThat(defaults.reportingStart()).isEqualTo("2026-01-01");
        assertThat(defaults.reportingEnd()).isEqualTo("2026-12-10");
        assertThat(defaults.shortCourseMaxHours()).isEqualTo(20);
        assertThat(defaults.trainingWarningDaysShort()).isEqualTo(15);
        assertThat(defaults.trainingWarningDaysLong()).isEqualTo(30);
        assertThat(defaults.certificationWarningDays()).isEqualTo(60);
        assertThat(defaults.roleRegexMode()).isEqualTo(RoleRegexMode.CONTAINS);
        assertThat(defaults.currency()).isEqualTo("EUR");
    }

    @Test
    void reportingStartAfterEndIsRejected() {
        assertThatThrownBy(() -> with(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 10), 20, 15, 30, 60).validated())
                .isInstanceOf(InvalidScenarioParametersException.class)
                .hasMessage("reportingStart must not be after reportingEnd.");
    }

    @Test
    void warningDaysOutsideZeroTo365AreRejected() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 12, 10);

        assertThatThrownBy(() -> with(start, end, 20, -1, 30, 60).validated()).hasMessage("trainingWarningDaysShort must be between 0 and 365.");
        assertThatThrownBy(() -> with(start, end, 20, 15, 366, 60).validated()).hasMessage("trainingWarningDaysLong must be between 0 and 365.");
        assertThatThrownBy(() -> with(start, end, 20, 15, 30, 400).validated()).hasMessage("certificationWarningDays must be between 0 and 365.");
        assertThat(with(start, end, 20, 0, 365, 0).validated()).isNotNull();
    }

    @Test
    void shortCourseMaxHoursMustBePositive() {
        assertThatThrownBy(() -> with(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 10), 0, 15, 30, 60).validated())
                .hasMessage("shortCourseMaxHours must be greater than 0.");
    }

    @Test
    void missingValuesAreRejected() {
        ScenarioParameters missing = new ScenarioParameters(null, null, null, 20, 15, 30, 60, null, null);

        assertThatThrownBy(missing::validated).hasMessage("Every parameter is required.");
    }
}
