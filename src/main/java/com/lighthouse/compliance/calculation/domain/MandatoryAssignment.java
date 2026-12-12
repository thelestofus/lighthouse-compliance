package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;

public record MandatoryAssignment(String personKey, String courseId, LocalDate targetDate) {
}
