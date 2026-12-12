package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ObligationBuilderTest {

    private static final String EMAIL = "p@example.invalid";

    private static ObligationPlan plan(PersonProfile person, List<ResolvedActivity> activities) {
        CourseCatalog catalog = Courses.catalog();
        EvidenceIndex evidence = new EvidenceIndex(activities, catalog, Hr.REFERENCE);
        return new ObligationBuilder(catalog, PiforGroupCodes.of(Courses.GROUPS), evidence)
                .build(List.of(person), Map.of(EMAIL, "Operational CACIB"), List.of());
    }

    @Test
    void groupCodesAreTrimmedDeduplicatedAndSorted() {
        assertThat(PiforGroupCodes.of(Courses.GROUPS).codes("Operational CACIB")).containsExactly("P1", "P2", "P9");
    }

    @Test
    void deadlineIsEntryPlusInitialDaysWithoutRegistration() {
        PersonProfile person = Hr.profile(Hr.active(EMAIL, "Entry Date", "2026-11-01"));

        ObligationPlan plan = plan(person, List.of());

        assertThat(plan.obligations()).containsExactly(
                new Obligation(EMAIL, "C-SHORT", ObligationKind.PIFOR, LocalDate.of(2026, 12, 1), DeadlineSource.ENTRY_PLUS_DAYS),
                new Obligation(EMAIL, "C-LONG", ObligationKind.PIFOR, LocalDate.of(2026, 12, 16), DeadlineSource.ENTRY_PLUS_DAYS));
    }

    @Test
    void internalizationDateWinsOverEntryDate() {
        PersonProfile person = Hr.profile(Hr.active(EMAIL, "Entry Date", "2020-01-01", "Internalization Date", "2026-11-10"));

        assertThat(plan(person, List.of()).obligations().get(0).deadline()).isEqualTo("2026-12-10");
    }

    @Test
    void earliestIfcamEndOfRegistrationWinsOverEntryPlusDays() {
        PersonProfile person = Hr.profile(Hr.active(EMAIL, "Entry Date", "2026-11-01"));
        List<ResolvedActivity> activities = List.of(
                Courses.resolved(Courses.ifcam("G-SHORT", EMAIL, LocalDate.of(2026, 12, 31), null), EMAIL),
                Courses.resolved(Courses.ifcam("G-SHORT", EMAIL, LocalDate.of(2026, 12, 20), null), EMAIL));

        ObligationPlan plan = plan(person, activities);

        assertThat(plan.obligations().get(0)).isEqualTo(new Obligation(EMAIL, "C-SHORT", ObligationKind.PIFOR,
                LocalDate.of(2026, 12, 20), DeadlineSource.IFCAM_END_OF_REGISTRATION));
        assertThat(plan.obligations().get(1).deadlineSource()).isEqualTo(DeadlineSource.ENTRY_PLUS_DAYS);
    }

    @Test
    void missingBaseDateProducesNoObligationAndAFinding() {
        PersonProfile person = Hr.profile(Hr.active(EMAIL, "Entry Date", ""));

        ObligationPlan plan = plan(person, List.of());

        assertThat(plan.obligations()).isEmpty();
        assertThat(plan.findings()).extracting(Finding::code).contains(FindingCode.NO_BASE_DATE);
    }

    @Test
    void unmappedCodeIsReportedOncePerCode() {
        PersonProfile person = Hr.profile(Hr.active(EMAIL));

        ObligationPlan plan = plan(person, List.of());

        assertThat(plan.findings()).containsExactly(new Finding(FindingCode.PIFOR_CODE_UNMAPPED, SubjectType.PIFOR_CODE, "P9",
                "Unmapped for 1 people."));
    }
}
