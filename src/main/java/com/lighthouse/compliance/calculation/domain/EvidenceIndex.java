package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.lighthouse.compliance.imports.domain.ActivityProvider;

public final class EvidenceIndex {

    private record PersonCourse(String personKey, String courseId) {
    }

    private static final class Accumulator {
        private LocalDate completionDate;
        private UUID completionActivityId;
        private boolean started;
        private LocalDate registrationEnd;

        void add(ActivityInput activity, LocalDate referenceDate) {
            started |= activity.hasProgress();
            if (activity.provider() == ActivityProvider.IFCAM && activity.registrationEnd() != null
                    && (registrationEnd == null || activity.registrationEnd().isBefore(registrationEnd))) {
                registrationEnd = activity.registrationEnd();
            }
            completionDate(activity).filter(date -> !date.isAfter(referenceDate)).ifPresent(date -> complete(activity.id(), date));
        }

        private void complete(UUID activityId, LocalDate date) {
            boolean earlier = completionDate == null || date.isBefore(completionDate)
                    || (date.equals(completionDate) && activityId.compareTo(completionActivityId) < 0);
            if (earlier) {
                completionDate = date;
                completionActivityId = activityId;
            }
        }

        CourseEvidence toEvidence() {
            return new CourseEvidence(Optional.ofNullable(completionDate), Optional.ofNullable(completionActivityId), started,
                    Optional.ofNullable(registrationEnd));
        }
    }

    private final Map<PersonCourse, CourseEvidence> evidence = new HashMap<>();

    public EvidenceIndex(List<ResolvedActivity> activities, CourseCatalog catalog, LocalDate referenceDate) {
        Map<PersonCourse, Accumulator> accumulators = new HashMap<>();
        for (ResolvedActivity resolved : activities) {
            Optional<String> person = resolved.identity().personKey();
            Optional<String> course = catalog.courseOf(resolved.activity());
            if (person.isPresent() && course.isPresent()) {
                accumulators.computeIfAbsent(new PersonCourse(person.get(), course.get()), ignored -> new Accumulator())
                        .add(resolved.activity(), referenceDate);
            }
        }
        accumulators.forEach((key, accumulator) -> evidence.put(key, accumulator.toEvidence()));
    }

    public CourseEvidence evidence(String personKey, String courseId) {
        return evidence.getOrDefault(new PersonCourse(personKey, courseId), CourseEvidence.NONE);
    }

    private static Optional<LocalDate> completionDate(ActivityInput activity) {
        if (!activity.completed()) {
            return Optional.empty();
        }
        return Optional.ofNullable(activity.completedOn() != null ? activity.completedOn() : activity.activityDate());
    }
}
