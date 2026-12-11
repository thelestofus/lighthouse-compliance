package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.TrainingStatus;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record ObligationFigures(List<ObligationResult> obligations) {

    public List<ObligationResult> overdue() {
        return with(ComplianceStatus.NON_COMPLIANT);
    }

    public List<ObligationResult> atRisk() {
        return with(ComplianceStatus.AT_RISK);
    }

    public List<ObligationResult> open() {
        return obligations.stream().filter(obligation -> obligation.getTrainingStatus() != TrainingStatus.COMPLETED).toList();
    }

    public List<ObligationResult> completed() {
        return obligations.stream().filter(obligation -> obligation.getTrainingStatus() == TrainingStatus.COMPLETED).toList();
    }

    public BigDecimal overdueHours() {
        return overdue().stream().map(ObligationResult::getDurationHours).filter(hours -> hours != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int overdueWithoutDuration() {
        return (int) overdue().stream().filter(obligation -> obligation.getDurationHours() == null).count();
    }

    public Optional<LocalDate> oldestOverdue() {
        return overdue().stream().map(ObligationResult::getDeadline).min(Comparator.naturalOrder());
    }

    public Optional<LocalDate> nextDue() {
        return open().stream().filter(obligation -> obligation.getComplianceStatus() != ComplianceStatus.NON_COMPLIANT)
                .map(ObligationResult::getDeadline).min(Comparator.naturalOrder());
    }

    private List<ObligationResult> with(ComplianceStatus status) {
        return obligations.stream().filter(obligation -> obligation.getComplianceStatus() == status).toList();
    }
}
