package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;

public record AssignmentInput(String emailKey, String courseId, boolean mandatory, LocalDate targetDate) {
}
