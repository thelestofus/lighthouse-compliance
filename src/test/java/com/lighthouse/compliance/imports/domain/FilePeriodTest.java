package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class FilePeriodTest {

    @Test
    void ifcamNameGivesTheExtractionDate() {
        FilePeriod period = FilePeriod.fromFileName(ActivityProvider.IFCAM, "20261118_Extract_IFCAM_synthetic.csv");

        assertThat(period.start()).isNull();
        assertThat(period.end()).isEqualTo(LocalDate.of(2026, 11, 18));
    }

    @Test
    void linkedInNameGivesTheRange() {
        FilePeriod period = FilePeriod.fromFileName(ActivityProvider.LINKEDIN_LEARNING,
                "LinkedIn_LearnerDetail_30Sep2026-31Oct2026.csv");

        assertThat(period.start()).isEqualTo(LocalDate.of(2026, 9, 30));
        assertThat(period.end()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(period.label()).isEqualTo("2026-09-30..2026-10-31");
    }

    @Test
    void pluralsightNameGivesTheMonth() {
        FilePeriod period = FilePeriod.fromFileName(ActivityProvider.PLURALSIGHT, "Pluralsight_CourseSummary_202610.csv");

        assertThat(period.start()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(period.end()).isEqualTo(LocalDate.of(2026, 10, 31));
    }

    @Test
    void unknownNameGivesNoPeriod() {
        for (ActivityProvider provider : ActivityProvider.values()) {
            FilePeriod period = FilePeriod.fromFileName(provider, "export.csv");

            assertThat(period.start()).isNull();
            assertThat(period.end()).isNull();
            assertThat(period.known()).isFalse();
        }
    }
}
