package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LinkedInActivityMapperTest {

    private static final String HOURS = "Hours Viewed (LinkedIn Learning and Organization Content Only)";
    private static final String PERCENT = "Percent Completed";
    private static final String STARTED = "Started (PST/PDT)";
    private static final String COMPLETED_AT = "Completed At (PST/PDT)";
    private static final FilePeriod OCTOBER = new FilePeriod(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 31));

    private final LinkedInActivityMapper mapper = new LinkedInActivityMapper();

    private MappedRow map(FilePeriod period, String... overrides) {
        List<String> columns = new ArrayList<>(List.of(
                "Email", "Ana.Silva@example.invalid",
                "Unique User ID", "U1",
                "Content ID", "CT1",
                PERCENT, "10%",
                HOURS, "00:15:00"));
        columns.addAll(List.of(overrides));
        FileContext context = new FileContext(period, IfcamMinutesComma.THOUSANDS_SEPARATOR);
        return mapper.map(Csv.row(2, columns.toArray(String[]::new)), context);
    }

    private static NormalizedActivity activity(MappedRow mapped) {
        assertThat(mapped.activity()).isPresent();
        return mapped.activity().orElseThrow();
    }

    @Test
    void durationBecomesDecimalHours() {
        assertThat(activity(map(OCTOBER, HOURS, "01:30:00")).observedHours()).isEqualTo(new BigDecimal("1.500000"));
    }

    @Test
    void plainNumberHoursAreKept() {
        assertThat(activity(map(OCTOBER, HOURS, "2.5")).observedHours()).isEqualByComparingTo("2.5");
    }

    @Test
    void emptyHoursStayMissing() {
        MappedRow mapped = map(OCTOBER, HOURS, "");

        assertThat(activity(mapped).observedHours()).isNull();
        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).contains("OBSERVED_HOURS_MISSING");
    }

    @Test
    void fullPercentCompletesTheRow() {
        NormalizedActivity result = activity(map(OCTOBER, PERCENT, "100%"));

        assertThat(result.completed()).isTrue();
        assertThat(result.progressPercent()).isEqualByComparingTo("100");
    }

    @Test
    void completedAtCompletesTheRowBelowFullProgress() {
        NormalizedActivity result = activity(map(OCTOBER, PERCENT, "40%", COMPLETED_AT, "10/23/26, 8:18 AM"));

        assertThat(result.completed()).isTrue();
        assertThat(result.progressPercent()).isEqualByComparingTo("40");
        assertThat(result.dates().completedOn()).isEqualTo(LocalDate.of(2026, 10, 23));
    }

    @Test
    void partialProgressWithoutCompletionDateIsNotCompleted() {
        assertThat(activity(map(OCTOBER, PERCENT, "40%")).completed()).isFalse();
    }

    @Test
    void progressAboveOneHundredRejectsTheRow() {
        MappedRow mapped = map(OCTOBER, PERCENT, "150%");

        assertThat(mapped.activity()).isEmpty();
        List<RowDiagnostic> errors = mapped.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code().equals("PROGRESS_OUT_OF_RANGE")).toList();
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0).severity()).isEqualTo(Severity.ERROR);
        assertThat(errors.get(0).outcome()).isEqualTo("ROW_REJECTED");
    }

    @Test
    void usDateTimeKeepsOnlyTheDate() {
        NormalizedActivity result = activity(map(OCTOBER, STARTED, "10/23/26, 8:18 AM"));

        assertThat(result.dates().startedOn()).isEqualTo(LocalDate.of(2026, 10, 23));
    }

    @Test
    void naturalKeyIncludesThePeriod() {
        NormalizedActivity result = activity(map(OCTOBER));

        assertThat(result.naturalKey()).isEqualTo("linkedin|U1|CT1|2026-09-30..2026-10-31");
        assertThat(result.provider()).isEqualTo(ActivityProvider.LINKEDIN_LEARNING);
        assertThat(result.sourceEmail()).isEqualTo("ana.silva@example.invalid");
        assertThat(result.sourcePersonRef()).isEqualTo("U1");
        assertThat(result.contentId()).isEqualTo("CT1");
    }

    @Test
    void naturalKeyEndsWithUnknownWithoutPeriod() {
        assertThat(activity(map(FilePeriod.none())).naturalKey()).isEqualTo("linkedin|U1|CT1|unknown");
    }

    @Test
    void veryLongDurationDigitsRejectTheRowInsteadOfThrowing() {
        MappedRow mapped = map(OCTOBER, HOURS, "99999999999999999999999:00:00");

        assertThat(mapped.activity()).isEmpty();
        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("VALUE_OUT_OF_RANGE");
    }

    @Test
    void plainHoursBeyondTheColumnRejectTheRow() {
        MappedRow mapped = map(OCTOBER, HOURS, "100000000");

        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("VALUE_OUT_OF_RANGE");
    }
}
