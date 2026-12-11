package com.lighthouse.compliance.calculation.domain;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ActivityInput(UUID id, ActivityProvider provider, String sourceEmail, String contentId, String groupingCode,
        String courseId, LocalDate registrationEnd, boolean completed, LocalDate completedOn, BigDecimal progressPercent,
        BigDecimal observedHours, LocalDate activityDate, String requestId) {

    public boolean hasProgress() {
        return positive(progressPercent) || positive(observedHours);
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }
}
