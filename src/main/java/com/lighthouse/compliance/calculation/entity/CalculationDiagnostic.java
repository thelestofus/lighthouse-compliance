package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.FindingCode;
import com.lighthouse.compliance.calculation.domain.SubjectType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "calculation_diagnostic")
public class CalculationDiagnostic {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    @Enumerated(EnumType.STRING)
    private FindingCode code;

    @Column(name = "subject_type")
    @Enumerated(EnumType.STRING)
    private SubjectType subjectType;

    @Column(name = "subject_id")
    private String subjectId;

    private String detail;

    public CalculationDiagnostic(UUID runId, FindingCode code, SubjectType subjectType, String subjectId, String detail) {
        this.runId = runId;
        this.code = code;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.detail = detail;
    }
}
