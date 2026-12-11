package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record CourseEvidence(Optional<LocalDate> completionDate, Optional<UUID> completionActivityId, boolean started,
        Optional<LocalDate> earliestRegistrationEnd) {

    public static final CourseEvidence NONE = new CourseEvidence(Optional.empty(), Optional.empty(), false, Optional.empty());
}
