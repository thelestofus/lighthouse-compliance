package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.DeadlineSource;
import com.lighthouse.compliance.calculation.domain.ObligationKind;
import com.lighthouse.compliance.calculation.domain.TrainingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "obligation_result")
public class ObligationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    @Column(name = "person_id")
    private UUID personId;

    @Column(name = "course_id")
    private String courseId;

    @Enumerated(EnumType.STRING)
    private ObligationKind kind;

    private LocalDate deadline;

    @Column(name = "deadline_source")
    @Enumerated(EnumType.STRING)
    private DeadlineSource deadlineSource;

    @Column(name = "window_days")
    private int windowDays;

    @Column(name = "duration_hours", precision = 14, scale = 6)
    private BigDecimal durationHours;

    @Column(name = "training_status")
    @Enumerated(EnumType.STRING)
    private TrainingStatus trainingStatus;

    @Column(name = "compliance_status")
    @Enumerated(EnumType.STRING)
    private ComplianceStatus complianceStatus;

    @Column(name = "evidence_date")
    private LocalDate evidenceDate;

    @Column(name = "evidence_activity_id")
    private UUID evidenceActivityId;

    @Column(name = "completed_late")
    private boolean completedLate;

    @Builder
    private ObligationResult(UUID runId, UUID personId, String courseId, ObligationKind kind, LocalDate deadline,
            DeadlineSource deadlineSource, int windowDays, BigDecimal durationHours, TrainingStatus trainingStatus,
            ComplianceStatus complianceStatus, LocalDate evidenceDate, UUID evidenceActivityId, boolean completedLate) {
        this.runId = runId;
        this.personId = personId;
        this.courseId = courseId;
        this.kind = kind;
        this.deadline = deadline;
        this.deadlineSource = deadlineSource;
        this.windowDays = windowDays;
        this.durationHours = durationHours;
        this.trainingStatus = trainingStatus;
        this.complianceStatus = complianceStatus;
        this.evidenceDate = evidenceDate;
        this.evidenceActivityId = evidenceActivityId;
        this.completedLate = completedLate;
    }
}
