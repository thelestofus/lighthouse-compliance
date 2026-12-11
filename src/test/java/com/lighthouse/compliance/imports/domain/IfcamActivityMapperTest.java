package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class IfcamActivityMapperTest {

    private static final String COMPLETION_TIME = "Date de la première complétude";
    private static final String COMPLETION_DATE = "1ère complétude";
    private static final String MINUTES = "Temps passé (min)";
    private static final FileContext THOUSANDS = new FileContext(FilePeriod.none(), IfcamMinutesComma.THOUSANDS_SEPARATOR);
    private static final FileContext DECIMAL = new FileContext(FilePeriod.none(), IfcamMinutesComma.DECIMAL_SEPARATOR);

    private final IfcamActivityMapper mapper = new IfcamActivityMapper();

    private MappedRow map(FileContext context, String... overrides) {
        List<String> columns = new ArrayList<>(List.of(
                "ExternalId", "EXT-1",
                "Code", "C1",
                "Email address", "ana.silva@example.invalid",
                "Start of registration", "01/09/2026",
                MINUTES, "60"));
        columns.addAll(List.of(overrides));
        return mapper.map(Csv.row(2, columns.toArray(String[]::new)), context);
    }

    private static NormalizedActivity activity(MappedRow mapped) {
        assertThat(mapped.activity()).isPresent();
        return mapped.activity().orElseThrow();
    }

    private static List<RowDiagnostic> withCode(MappedRow mapped, String code) {
        return mapped.diagnostics().stream().filter(diagnostic -> diagnostic.code().equals(code)).toList();
    }

    @Test
    void completionDateTimeAloneCompletesTheRow() {
        NormalizedActivity result = activity(map(THOUSANDS, COMPLETION_TIME, "05/10/2026 10:00"));

        assertThat(result.completed()).isTrue();
        assertThat(result.dates().completedOn()).isEqualTo(LocalDate.of(2026, 10, 5));
    }

    @Test
    void completionDateAloneCompletesTheRow() {
        NormalizedActivity result = activity(map(THOUSANDS, COMPLETION_DATE, "12/10/2026"));

        assertThat(result.completed()).isTrue();
        assertThat(result.dates().completedOn()).isEqualTo(LocalDate.of(2026, 10, 12));
    }

    @Test
    void completionDateTimeWinsWhenBothColumnsArePresent() {
        NormalizedActivity result = activity(map(THOUSANDS, COMPLETION_TIME, "05/10/2026 10:00", COMPLETION_DATE, "12/10/2026"));

        assertThat(result.dates().completedOn()).isEqualTo(LocalDate.of(2026, 10, 5));
    }

    @Test
    void successAndFullProgressWithoutDatesDoNotComplete() {
        MappedRow mapped = map(THOUSANDS, "Success", "Yes", "Progression %", "100");

        assertThat(activity(mapped).completed()).isFalse();
        assertThat(activity(mapped).dates().completedOn()).isNull();
        List<RowDiagnostic> conflicts = withCode(mapped, "COMPLETION_EVIDENCE_CONFLICT");
        assertThat(conflicts).hasSize(1);
        assertThat(conflicts.get(0).severity()).isEqualTo(Severity.INFO);
    }

    @Test
    void ninetyMinutesAreOneAndAHalfHours() {
        NormalizedActivity result = activity(map(THOUSANDS, MINUTES, "90", "Durée estimée (en minutes)", "120"));

        assertThat(result.observedHours()).isEqualTo(new BigDecimal("1.500000"));
        assertThat(result.estimatedHours()).isEqualTo(new BigDecimal("2.000000"));
    }

    @Test
    void commaMinutesAreThousandsByDefault() {
        MappedRow mapped = map(THOUSANDS, MINUTES, "1,146");

        assertThat(activity(mapped).observedHours()).isEqualTo(new BigDecimal("19.100000"));
        List<RowDiagnostic> warnings = withCode(mapped, "MINUTES_COMMA_INTERPRETED");
        assertThat(warnings).hasSize(1);
        assertThat(warnings.get(0).severity()).isEqualTo(Severity.WARNING);
        assertThat(warnings.get(0).rawValue()).isEqualTo("1,146");
        assertThat(warnings.get(0).outcome()).isEqualTo("READ_AS_THOUSANDS");
        assertThat(mapped.diagnostics()).anyMatch(diagnostic -> diagnostic.severity() == Severity.WARNING);
    }

    @Test
    void commaMinutesCanBeReadAsDecimal() {
        MappedRow mapped = map(DECIMAL, MINUTES, "1,146");

        assertThat(activity(mapped).observedHours()).isEqualTo(new BigDecimal("0.019100"));
        List<RowDiagnostic> warnings = withCode(mapped, "MINUTES_COMMA_INTERPRETED");
        assertThat(warnings).hasSize(1);
        assertThat(warnings.get(0).severity()).isEqualTo(Severity.WARNING);
        assertThat(warnings.get(0).rawValue()).isEqualTo("1,146");
        assertThat(warnings.get(0).outcome()).isEqualTo("READ_AS_DECIMAL");
    }

    @Test
    void emptyMinutesStayMissing() {
        MappedRow mapped = map(THOUSANDS, MINUTES, "");

        assertThat(activity(mapped).observedHours()).isNull();
        List<RowDiagnostic> missing = withCode(mapped, "OBSERVED_HOURS_MISSING");
        assertThat(missing).hasSize(1);
        assertThat(missing.get(0).severity()).isEqualTo(Severity.INFO);
        assertThat(missing.get(0).outcome()).isEqualTo("KEPT_AS_MISSING");
    }

    @Test
    void activityDateIsLastAccessFirst() {
        NormalizedActivity result = activity(map(THOUSANDS,
                "Dernier accès", "20/10/2026", COMPLETION_DATE, "12/10/2026"));

        assertThat(result.dates().activityDate()).isEqualTo(LocalDate.of(2026, 10, 20));
    }

    @Test
    void activityDateFallsBackToCompletion() {
        NormalizedActivity result = activity(map(THOUSANDS, COMPLETION_DATE, "12/10/2026"));

        assertThat(result.dates().activityDate()).isEqualTo(LocalDate.of(2026, 10, 12));
    }

    @Test
    void activityDateFallsBackToRegistrationStart() {
        NormalizedActivity result = activity(map(THOUSANDS));

        assertThat(result.dates().activityDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(result.dates().registrationStart()).isEqualTo(LocalDate.of(2026, 9, 1));
    }

    @Test
    void naturalKeyUsesExternalIdCodeAndRegistrationStart() {
        NormalizedActivity result = activity(map(THOUSANDS));

        assertThat(result.naturalKey()).isEqualTo("ifcam|EXT-1|C1|2026-09-01");
        assertThat(result.provider()).isEqualTo(ActivityProvider.IFCAM);
        assertThat(result.sourcePersonRef()).isEqualTo("EXT-1");
        assertThat(result.sourceEmail()).isEqualTo("ana.silva@example.invalid");
        assertThat(result.contentId()).isEqualTo("C1");
    }

    @Test
    void missingExternalIdRejectsTheRow() {
        MappedRow mapped = map(THOUSANDS, "ExternalId", "");

        assertThat(mapped.activity()).isEmpty();
        assertThat(mapped.rowNumber()).isEqualTo(2);
        List<RowDiagnostic> errors = withCode(mapped, "MISSING_VALUE");
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0).severity()).isEqualTo(Severity.ERROR);
        assertThat(errors.get(0).column()).isEqualTo("ExternalId");
        assertThat(errors.get(0).outcome()).isEqualTo("ROW_REJECTED");
    }

    @Test
    void progressAboveOneHundredRejectsTheRow() {
        MappedRow mapped = map(THOUSANDS, "Progression %", "101");

        assertThat(mapped.activity()).isEmpty();
        assertThat(withCode(mapped, "PROGRESS_OUT_OF_RANGE")).hasSize(1);
    }

    @Test
    void negativeProgressRejectsTheRow() {
        MappedRow mapped = map(THOUSANDS, "Progression %", "-1");

        assertThat(withCode(mapped, "PROGRESS_OUT_OF_RANGE")).hasSize(1);
    }

    @Test
    void minutesThatOverflowTheHoursColumnRejectTheRow() {
        MappedRow mapped = map(THOUSANDS, MINUTES, "99999999999");

        assertThat(mapped.activity()).isEmpty();
        assertThat(withCode(mapped, "VALUE_OUT_OF_RANGE")).hasSize(1);
    }

    @Test
    void nulCharacterInAnyCellRejectsTheRow() {
        MappedRow mapped = map(THOUSANDS, "Formation", "bad\u0000title");

        assertThat(mapped.activity()).isEmpty();
        assertThat(withCode(mapped, "INVALID_CHARACTER")).hasSize(1);
    }
}
