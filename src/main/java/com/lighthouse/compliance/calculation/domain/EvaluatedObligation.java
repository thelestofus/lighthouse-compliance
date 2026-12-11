package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record EvaluatedObligation(Obligation obligation, TrainingStatus trainingStatus, ComplianceStatus complianceStatus,
        Optional<LocalDate> evidenceDate, Optional<UUID> evidenceActivityId, int windowDays, Optional<BigDecimal> durationHours,
        boolean completedLate) {
}
