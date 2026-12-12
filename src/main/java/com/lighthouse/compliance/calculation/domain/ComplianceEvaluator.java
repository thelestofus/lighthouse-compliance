package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

public final class ComplianceEvaluator {

    private final ScenarioParameters parameters;
    private final CourseCatalog catalog;
    private final EvidenceIndex evidence;

    public ComplianceEvaluator(ScenarioParameters parameters, CourseCatalog catalog, EvidenceIndex evidence) {
        this.parameters = parameters;
        this.catalog = catalog;
        this.evidence = evidence;
    }

    public EvaluatedObligation evaluate(Obligation obligation) {
        if (obligation.kind() == ObligationKind.CERTIFICATION) {
            return evaluateCertification(obligation);
        }
        CourseEvidence courseEvidence = evidence.evidence(obligation.personKey(), obligation.courseId());
        Optional<BigDecimal> duration = catalog.durationHours(obligation.courseId());
        int window = windowDays(duration);
        LocalDate reference = parameters.referenceDate();
        boolean completed = courseEvidence.completionDate().isPresent();
        boolean overdue = obligation.deadline().isBefore(reference);
        boolean late = courseEvidence.completionDate().map(date -> date.isAfter(obligation.deadline())).orElse(false);
        return new EvaluatedObligation(obligation, trainingStatus(completed, overdue, courseEvidence.started()),
                complianceStatus(completed, overdue, obligation.deadline().minusDays(window), reference),
                courseEvidence.completionDate(), courseEvidence.completionActivityId(), window, duration, late);
    }

    private EvaluatedObligation evaluateCertification(Obligation obligation) {
        LocalDate reference = parameters.referenceDate();
        boolean expired = obligation.deadline().isBefore(reference);
        LocalDate windowStart = obligation.deadline().minusDays(parameters.certificationWarningDays());
        ComplianceStatus status = expired ? ComplianceStatus.NON_COMPLIANT
                : windowStart.isAfter(reference) ? ComplianceStatus.COMPLIANT : ComplianceStatus.AT_RISK;
        return new EvaluatedObligation(obligation, expired ? TrainingStatus.NOT_COMPLETED : TrainingStatus.COMPLETED, status,
                Optional.empty(), Optional.empty(), parameters.certificationWarningDays(), Optional.empty(), false);
    }

    public PersonState personState(PersonProfile person, Collection<EvaluatedObligation> obligations) {
        if (!person.active()) {
            return PersonState.NOT_APPLICABLE;
        }
        if (anyWith(obligations, ComplianceStatus.NON_COMPLIANT)) {
            return PersonState.NON_COMPLIANT;
        }
        if (!person.buSupported()) {
            return PersonState.UNRESOLVED;
        }
        if (anyWith(obligations, ComplianceStatus.AT_RISK)) {
            return PersonState.AT_RISK;
        }
        return obligations.isEmpty() ? PersonState.NOT_APPLICABLE : PersonState.COMPLIANT;
    }

    private int windowDays(Optional<BigDecimal> duration) {
        boolean longCourse = duration.map(hours -> hours.compareTo(BigDecimal.valueOf(parameters.shortCourseMaxHours())) > 0).orElse(false);
        return longCourse ? parameters.trainingWarningDaysLong() : parameters.trainingWarningDaysShort();
    }

    private static TrainingStatus trainingStatus(boolean completed, boolean overdue, boolean started) {
        if (completed) {
            return TrainingStatus.COMPLETED;
        }
        if (overdue) {
            return TrainingStatus.NOT_COMPLETED;
        }
        return started ? TrainingStatus.IN_PROGRESS : TrainingStatus.NOT_STARTED;
    }

    private static ComplianceStatus complianceStatus(boolean completed, boolean overdue, LocalDate windowStart, LocalDate reference) {
        if (completed) {
            return ComplianceStatus.COMPLIANT;
        }
        if (overdue) {
            return ComplianceStatus.NON_COMPLIANT;
        }
        return windowStart.isAfter(reference) ? ComplianceStatus.COMPLIANT : ComplianceStatus.AT_RISK;
    }

    private static boolean anyWith(Collection<EvaluatedObligation> obligations, ComplianceStatus status) {
        return obligations.stream().anyMatch(obligation -> obligation.complianceStatus() == status);
    }
}
