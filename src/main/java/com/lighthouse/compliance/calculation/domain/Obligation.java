package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;

public record Obligation(String personKey, String courseId, ObligationKind kind, LocalDate deadline,
        DeadlineSource deadlineSource) {
}
