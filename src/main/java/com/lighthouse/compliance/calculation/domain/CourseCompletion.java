package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.UUID;

public record CourseCompletion(UUID activityId, String personKey, String courseId, LocalDate completedOn) {
}
