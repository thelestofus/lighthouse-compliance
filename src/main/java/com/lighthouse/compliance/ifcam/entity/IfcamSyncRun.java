package com.lighthouse.compliance.ifcam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ifcam_sync_run")
public class IfcamSyncRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scenario_id")
    private UUID scenarioId;

    @Column(name = "calculation_run_id")
    private UUID calculationRunId;

    @Column(name = "reference_date")
    private LocalDate referenceDate;

    private String status;
    private int kept;
    private int added;
    private int removed;

    @Column(name = "modified_records")
    private int modifiedRecords;

    @Column(name = "field_changes")
    private int fieldChanges;

    private int exceptions;
    private int quarantined;

    @Column(name = "directory_sha256")
    private String directorySha256;

    @Column(name = "change_report_sha256")
    private String changeReportSha256;

    @Column(name = "directory_object_key")
    private String directoryObjectKey;

    @Column(name = "change_report_object_key")
    private String changeReportObjectKey;

    @Column(name = "changes_by_field")
    private String changesByField;

    private String causes;
    private String normalization;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "correlation_id")
    private String correlationId;

    @Builder
    private IfcamSyncRun(UUID scenarioId, UUID calculationRunId, LocalDate referenceDate, int kept, int added, int removed,
            int modifiedRecords, int fieldChanges, int exceptions, int quarantined, String directorySha256,
            String changeReportSha256, String directoryObjectKey, String changeReportObjectKey, String changesByField,
            String causes, String normalization, String createdBy, Instant createdAt, String correlationId) {
        this.scenarioId = scenarioId;
        this.calculationRunId = calculationRunId;
        this.referenceDate = referenceDate;
        this.status = "COMPLETED";
        this.kept = kept;
        this.added = added;
        this.removed = removed;
        this.modifiedRecords = modifiedRecords;
        this.fieldChanges = fieldChanges;
        this.exceptions = exceptions;
        this.quarantined = quarantined;
        this.directorySha256 = directorySha256;
        this.changeReportSha256 = changeReportSha256;
        this.directoryObjectKey = directoryObjectKey;
        this.changeReportObjectKey = changeReportObjectKey;
        this.changesByField = changesByField;
        this.causes = causes;
        this.normalization = normalization;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.correlationId = correlationId;
    }
}
