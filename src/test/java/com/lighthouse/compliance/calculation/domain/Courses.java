package com.lighthouse.compliance.calculation.domain;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Courses {

    static final List<Map<String, String>> CATALOGUE = List.of(
            Hr.row("CourseID", "C-SHORT", "Provider", "IFCAM", "ProviderContentID", "G-SHORT", "DurationHours", "2"),
            Hr.row("CourseID", "C-LONG", "Provider", "IFCAM", "ProviderContentID", "G-LONG", "DurationHours", "25"),
            Hr.row("CourseID", "C-UNKNOWN", "Provider", "LinkedIn", "ProviderContentID", "LI-1", "DurationHours", ""),
            Hr.row("CourseID", "C-PS", "Provider", "Pluralsight", "ProviderContentID", "PS-1", "DurationHours", "3"));
    static final List<Map<String, String>> MAPPING = List.of(
            Hr.row("PIFORCode", "P1", "CourseID", "C-SHORT", "ProviderContentID", "G-SHORT", "InitialDeadlineDays", "30"),
            Hr.row("PIFORCode", "P2", "CourseID", "C-LONG", "ProviderContentID", "G-LONG", "InitialDeadlineDays", "45"));
    static final List<Map<String, String>> GROUPS = List.of(
            Hr.row("Trainings groups target", "Operational CACIB", "PIFOR training list (pipe separated)", " P2 | P1 |P1| P9 "));

    private Courses() {
    }

    static CourseCatalog catalog() {
        return new CourseCatalog(CATALOGUE, MAPPING, List.of());
    }

    static ActivityInput ifcam(String groupingCode, String email, LocalDate registrationEnd, LocalDate completedOn) {
        return new ActivityInput(UUID.randomUUID(), ActivityProvider.IFCAM, email, "code", groupingCode, null, registrationEnd,
                completedOn != null, completedOn, null, null, completedOn, null);
    }

    static ActivityInput linkedIn(String contentId, String email, boolean completed, LocalDate completedOn, LocalDate activityDate,
            BigDecimal hours) {
        return new ActivityInput(UUID.randomUUID(), ActivityProvider.LINKEDIN_LEARNING, email, contentId, null, null, null,
                completed, completedOn, null, hours, activityDate, null);
    }

    static ResolvedActivity resolved(ActivityInput activity, String personKey) {
        return new ResolvedActivity(activity, Identity.resolved(personKey));
    }
}
