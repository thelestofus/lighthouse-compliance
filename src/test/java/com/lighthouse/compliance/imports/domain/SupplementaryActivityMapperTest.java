package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SupplementaryActivityMapperTest {

    private final SupplementaryActivityMapper mapper = new SupplementaryActivityMapper();

    private MappedRow map(String... overrides) {
        List<String> columns = new ArrayList<>(List.of(
                "ActivityID", "A1",
                "EmployeeEmail", "Ana@Example.invalid",
                "ProviderContentID", "PC1"));
        columns.addAll(List.of(overrides));
        FileContext context = new FileContext(FilePeriod.none(), IfcamMinutesComma.THOUSANDS_SEPARATOR);
        return mapper.map(Csv.row(2, columns.toArray(String[]::new)), context);
    }

    @Test
    void mapsTheSupplementaryColumns() {
        NormalizedActivity result = map("CompletionDate", "2026-10-05", "ActivityDate", "2026-10-03", "Hours", "2.5",
                "RequestID", "R1", "ProgressPercent", "40").activity().orElseThrow();

        assertThat(result.provider()).isEqualTo(ActivityProvider.SUPPLEMENTARY);
        assertThat(result.naturalKey()).isEqualTo("supplementary|A1");
        assertThat(result.sourceEmail()).isEqualTo("ana@example.invalid");
        assertThat(result.contentId()).isEqualTo("PC1");
        assertThat(result.completed()).isTrue();
        assertThat(result.dates().completedOn()).isEqualTo(LocalDate.of(2026, 10, 5));
        assertThat(result.dates().activityDate()).isEqualTo(LocalDate.of(2026, 10, 3));
        assertThat(result.observedHours()).isEqualByComparingTo("2.5");
        assertThat(result.requestId()).isEqualTo("R1");
    }

    @Test
    void courseIdIsTheFallbackContentId() {
        NormalizedActivity result = map("ProviderContentID", "", "CourseID", "C9").activity().orElseThrow();

        assertThat(result.contentId()).isEqualTo("C9");
    }

    @Test
    void fullProgressCompletesWithoutACompletionDate() {
        NormalizedActivity result = map("ProgressPercent", "100", "Hours", "").activity().orElseThrow();

        assertThat(result.completed()).isTrue();
        assertThat(result.observedHours()).isNull();
        assertThat(result.requestId()).isNull();
    }

    @Test
    void partialProgressWithoutDateIsNotCompleted() {
        NormalizedActivity result = map("ProgressPercent", "99").activity().orElseThrow();

        assertThat(result.completed()).isFalse();
    }

    @Test
    void activityDateFallsBackToTheCompletionDate() {
        NormalizedActivity result = map("CompletionDate", "2026-10-05").activity().orElseThrow();

        assertThat(result.dates().activityDate()).isEqualTo(LocalDate.of(2026, 10, 5));
    }

    @Test
    void hoursBeyondTheColumnAreRejected() {
        MappedRow mapped = map("Hours", "100000000");

        assertThat(mapped.activity()).isEmpty();
        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("VALUE_OUT_OF_RANGE");
    }

    @Test
    void progressBeyondTheColumnIsRejected() {
        MappedRow mapped = map("ProgressPercent", "1000000");

        assertThat(mapped.activity()).isEmpty();
        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("VALUE_OUT_OF_RANGE");
    }

    @Test
    void estimatedHoursStayMissing() {
        assertThat(map().activity().orElseThrow().estimatedHours()).isNull();
        assertThat(map("Hours", "1").activity().orElseThrow().observedHours()).isEqualTo(new BigDecimal("1"));
    }
}
