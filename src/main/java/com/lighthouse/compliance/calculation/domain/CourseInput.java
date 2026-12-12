package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.util.Optional;

public record CourseInput(String courseId, String provider, String providerContentId, Optional<BigDecimal> durationHours) {
}
