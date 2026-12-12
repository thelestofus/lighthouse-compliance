package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;

public record ScenarioParameters(
        LocalDate referenceDate,
        LocalDate reportingStart,
        LocalDate reportingEnd,
        int shortCourseMaxHours,
        int trainingWarningDaysShort,
        int trainingWarningDaysLong,
        int certificationWarningDays,
        RoleRegexMode roleRegexMode,
        String currency) {

    private static final int MAX_WARNING_DAYS = 365;

    public static ScenarioParameters defaults() {
        return new ScenarioParameters(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 10),
                20, 15, 30, 60, RoleRegexMode.CONTAINS, "EUR");
    }

    public ScenarioParameters validated() {
        require(referenceDate != null && reportingStart != null && reportingEnd != null && roleRegexMode != null
                && currency != null && !currency.isBlank(), "Every parameter is required.");
        require(!reportingStart.isAfter(reportingEnd), "reportingStart must not be after reportingEnd.");
        require(shortCourseMaxHours > 0, "shortCourseMaxHours must be greater than 0.");
        require(validWarning(trainingWarningDaysShort), "trainingWarningDaysShort must be between 0 and 365.");
        require(validWarning(trainingWarningDaysLong), "trainingWarningDaysLong must be between 0 and 365.");
        require(validWarning(certificationWarningDays), "certificationWarningDays must be between 0 and 365.");
        return this;
    }

    public ScenarioParameters withReportingPeriod(LocalDate start, LocalDate end) {
        return new ScenarioParameters(referenceDate, start, end, shortCourseMaxHours, trainingWarningDaysShort, trainingWarningDaysLong,
                certificationWarningDays, roleRegexMode, currency);
    }

    private static boolean validWarning(int days) {
        return days >= 0 && days <= MAX_WARNING_DAYS;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new InvalidScenarioParametersException(message);
        }
    }
}
