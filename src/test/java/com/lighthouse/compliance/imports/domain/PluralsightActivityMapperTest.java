package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PluralsightActivityMapperTest {

    private static final String COMPLETION = "CompletionPercentage";

    private final PluralsightActivityMapper mapper = new PluralsightActivityMapper();

    private MappedRow map(String... overrides) {
        List<String> columns = new ArrayList<>(List.of(
                "Email", "pedro@example.invalid",
                "ContentId", "P1",
                "Year", "2026",
                "Month", "10",
                "TotalHours", "1.5",
                "ContentDuration", "2",
                "LastViewDate", "2026-10-10",
                COMPLETION, "0.1"));
        columns.addAll(List.of(overrides));
        FileContext context = new FileContext(FilePeriod.none(), IfcamMinutesComma.THOUSANDS_SEPARATOR);
        return mapper.map(Csv.row(2, columns.toArray(String[]::new)), context);
    }

    private static NormalizedActivity activity(MappedRow mapped) {
        assertThat(mapped.activity()).isPresent();
        return mapped.activity().orElseThrow();
    }

    @Test
    void rawOneIsCompletedAtOneHundredPercent() {
        NormalizedActivity result = activity(map(COMPLETION, "1"));

        assertThat(result.completed()).isTrue();
        assertThat(result.progressPercent()).isEqualByComparingTo("100");
    }

    @Test
    void rawHalfIsFiftyPercentAndNotCompleted() {
        NormalizedActivity result = activity(map(COMPLETION, "0.5"));

        assertThat(result.completed()).isFalse();
        assertThat(result.progressPercent()).isEqualByComparingTo("50");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.2", "-0.1"})
    void completionOutsideZeroToOneRejectsTheRow(String raw) {
        MappedRow mapped = map(COMPLETION, raw);

        assertThat(mapped.activity()).isEmpty();
        List<RowDiagnostic> errors = mapped.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code().equals("COMPLETION_OUT_OF_RANGE")).toList();
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0).severity()).isEqualTo(Severity.ERROR);
        assertThat(errors.get(0).outcome()).isEqualTo("ROW_REJECTED");
    }

    @Test
    void observedHoursComeFromTotalHoursAndEstimatedFromDuration() {
        NormalizedActivity result = activity(map("TotalHours", "1.5", "ContentDuration", "2"));

        assertThat(result.observedHours()).isEqualByComparingTo("1.5");
        assertThat(result.estimatedHours()).isEqualByComparingTo("2");
    }

    @Test
    void naturalKeyUsesEmailContentAndMonth() {
        NormalizedActivity result = activity(map());

        assertThat(result.naturalKey()).isEqualTo("pluralsight|pedro@example.invalid|P1|2026-10");
        assertThat(result.provider()).isEqualTo(ActivityProvider.PLURALSIGHT);
        assertThat(result.sourceEmail()).isEqualTo("pedro@example.invalid");
        assertThat(result.contentId()).isEqualTo("P1");
    }
}
