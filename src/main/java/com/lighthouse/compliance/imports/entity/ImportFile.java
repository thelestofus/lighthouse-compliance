package com.lighthouse.compliance.imports.entity;

import com.lighthouse.compliance.imports.domain.DatasetKind;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.domain.FilePeriod;
import com.lighthouse.compliance.imports.domain.ProcessingCounts;
import com.lighthouse.compliance.imports.domain.Sha256;
import com.lighthouse.compliance.imports.domain.UploadedFile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "import_file")
public class ImportFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "batch_id")
    private UUID batchId;

    @Column(name = "position")
    private int position;

    @Column(name = "original_name")
    private String originalName;

    @Column(name = "size_bytes")
    private long sizeBytes;

    private String sha256;

    @Column(name = "dataset_type")
    @Enumerated(EnumType.STRING)
    private DatasetType datasetType;

    @Column(name = "dataset_kind")
    @Enumerated(EnumType.STRING)
    private DatasetKind datasetKind;

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    private FileStatus status;

    @Column(name = "rows_read")
    private int rowsRead;

    @Column(name = "records_created")
    private int recordsCreated;

    @Column(name = "records_updated")
    private int recordsUpdated;

    @Column(name = "records_unchanged")
    private int recordsUnchanged;

    @Column(name = "rows_rejected")
    private int rowsRejected;

    @Column(name = "rows_with_warnings")
    private int rowsWithWarnings;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "learning_publish_pending")
    private boolean learningPublishPending;

    private ImportFile(UUID batchId, int position, UploadedFile upload) {
        this.batchId = batchId;
        this.position = position;
        this.originalName = upload.name();
        this.sizeBytes = upload.content().length;
        this.sha256 = Sha256.hex(upload.content());
        this.status = FileStatus.PENDING;
    }

    public static ImportFile pending(UUID batchId, int position, UploadedFile upload) {
        return new ImportFile(batchId, position, upload);
    }

    public void markProcessed(DatasetType type, FilePeriod period, ProcessingCounts counts, Instant now) {
        this.status = FileStatus.PROCESSED;
        this.datasetType = type;
        this.datasetKind = type.kind();
        this.periodStart = period.start();
        this.periodEnd = period.end();
        this.rowsRead = counts.rowsRead();
        this.recordsCreated = counts.created();
        this.recordsUpdated = counts.updated();
        this.recordsUnchanged = counts.unchanged();
        this.rowsRejected = counts.rejected();
        this.rowsWithWarnings = counts.rowsWithWarnings();
        this.processedAt = now;
    }

    public void markRejected(Instant now) {
        this.status = FileStatus.REJECTED;
        this.processedAt = now;
    }

    public void requestLearningPublish() {
        this.learningPublishPending = true;
    }

    public void completeLearningPublish() {
        this.learningPublishPending = false;
    }

    public ProcessingCounts counts() {
        return new ProcessingCounts(rowsRead, recordsCreated, recordsUpdated, recordsUnchanged, rowsRejected, rowsWithWarnings);
    }
}
