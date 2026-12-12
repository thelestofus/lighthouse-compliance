package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.calculation.repository.UnmatchedSourceRow;
import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivityView;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchSummary;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchView;
import com.lighthouse.compliance.imports.dto.ImportViews.Counts;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticCounts;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticView;
import com.lighthouse.compliance.imports.dto.ImportViews.FileView;
import com.lighthouse.compliance.imports.dto.ImportViews.ProviderSummary;
import com.lighthouse.compliance.imports.dto.ImportViews.SourceRecordView;
import com.lighthouse.compliance.imports.dto.ImportViews.UnmatchedRowView;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.DiagnosticRow;
import com.lighthouse.compliance.imports.repository.ProviderSourceTotals;
import com.lighthouse.compliance.imports.repository.ProviderTotals;
import com.lighthouse.compliance.imports.repository.SeverityCount;
import com.lighthouse.compliance.imports.repository.SourceRef;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class ImportViewMapper {

    private static final DiagnosticCounts NO_DIAGNOSTICS = new DiagnosticCounts(0, 0, 0);

    public UnmatchedRowView unmatchedRowView(UnmatchedSourceRow row) {
        return new UnmatchedRowView(row.getFileId(), row.getFileName(), row.getRowNumber(), row.getStatus().name(),
                row.getProvider().name(), row.getSourceEmail(), row.getContentId(), row.getContentName(),
                row.getActivityDate(), row.getObservedHours(), row.isCompleted());
    }

    public <T> ImportViews.Page<T> page(Page<?> source, List<T> items) {
        return ImportViews.Page.of(items, source.getNumber(), source.getSize(), source.getTotalElements());
    }

    public BatchSummary batchSummary(ImportBatch batch, List<ImportFile> files, Optional<Map<UUID, Integer>> unmatched) {
        return new BatchSummary(batch.getId(), batch.getStatus().name(), batch.getRequestedByUsername(), batch.getCreatedAt(),
                batch.getFinishedAt(), batch.getFilesTotal(), filesProcessed(files), counts(files, unmatched));
    }

    public BatchView batchView(ImportBatch batch, List<ImportFile> files, Map<UUID, DiagnosticCounts> diagnostics,
            Optional<Map<UUID, Integer>> unmatched) {
        return new BatchView(batch.getId(), batch.getStatus().name(), batch.getRequestedByUsername(), batch.getCreatedAt(),
                batch.getStartedAt(), batch.getFinishedAt(), batch.getFilesTotal(), filesProcessed(files), counts(files, unmatched),
                batch.getFailureClass(), files.stream().map(file -> fileView(file, diagnostics, unmatched)).toList());
    }

    public Map<UUID, DiagnosticCounts> diagnosticCounts(List<SeverityCount> counts) {
        Map<UUID, Map<Severity, Long>> perFile = counts.stream().collect(Collectors.groupingBy(SeverityCount::getFileId,
                Collectors.groupingBy(SeverityCount::getSeverity, Collectors.summingLong(SeverityCount::getTotal))));
        return perFile.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> new DiagnosticCounts(
                total(entry.getValue(), Severity.ERROR), total(entry.getValue(), Severity.WARNING),
                total(entry.getValue(), Severity.INFO))));
    }

    public DiagnosticView diagnosticView(DiagnosticRow row) {
        return new DiagnosticView(row.getId(), row.getFileId(), row.getFileName(), row.getRowNumber(),
                row.getSeverity().name(), row.getCode(), row.getColumnName(), row.getRawValue(), row.getOutcome(),
                row.getDetail());
    }

    public ProviderSummary providerSummary(ProviderTotals totals, Optional<ProviderSourceTotals> sources) {
        return new ProviderSummary(totals.getProvider().name(), totals.getActivities(), totals.getCompleted(),
                totals.getPeople(), Optional.ofNullable(totals.getObservedHours()).orElse(BigDecimal.ZERO),
                totals.getActivitiesWithoutHours(), sources.map(ProviderSourceTotals::getSourceRows).orElse(0L),
                sources.map(ProviderSourceTotals::getLastImportedAt).orElse(null));
    }

    public ActivityView activityView(LearningActivity activity, List<SourceRef> sources) {
        return new ActivityView(activity.getId(), activity.getProvider().name(), activity.getSourcePersonRef(),
                activity.getSourceEmail(), activity.getContentId(), activity.getContentName(), activity.getContentType(),
                activity.isCompleted(), activity.getCompletedOn(), activity.getProgressPercent(), activity.getObservedHours(),
                activity.getEstimatedHours(), activity.getActivityDate(), activity.getIdentityStatus().name(),
                sources.stream().map(ImportViewMapper::activitySource).toList());
    }

    public SourceRecordView sourceRecordView(SourceRecord record, List<SourceRef> sources) {
        return new SourceRecordView(record.getId(), record.getDatasetType().name(), record.getNaturalKey(), record.getValues(),
                record.isPresentInLatest(), sources.stream().map(ImportViewMapper::activitySource).toList());
    }

    private FileView fileView(ImportFile file, Map<UUID, DiagnosticCounts> diagnostics, Optional<Map<UUID, Integer>> unmatched) {
        return new FileView(file.getId(), file.getPosition(), file.getOriginalName(),
                file.getDatasetType() == null ? null : file.getDatasetType().name(),
                file.getDatasetKind() == null ? null : file.getDatasetKind().name(), file.getPeriodStart(), file.getPeriodEnd(),
                file.getSizeBytes(), file.getSha256(), file.getStatus().name(), file.getProcessedAt(), counts(List.of(file), unmatched),
                diagnostics.getOrDefault(file.getId(), NO_DIAGNOSTICS));
    }

    private static ActivitySource activitySource(SourceRef source) {
        return new ActivitySource(source.getBatchId(), source.getFileId(), source.getFileName(), source.getRowNumber(),
                source.getOutcome().name());
    }

    private static int total(Map<Severity, Long> bySeverity, Severity severity) {
        return bySeverity.getOrDefault(severity, 0L).intValue();
    }

    private static int filesProcessed(List<ImportFile> files) {
        return (int) files.stream().filter(file -> file.getStatus() != FileStatus.PENDING).count();
    }

    private static Counts counts(List<ImportFile> files, Optional<Map<UUID, Integer>> unmatched) {
        int rowsRead = sum(files, ImportFile::getRowsRead);
        int rejected = sum(files, ImportFile::getRowsRejected);
        Integer unmatchedRows = unmatched.map(byFile -> sum(files, file -> byFile.getOrDefault(file.getId(), 0))).orElse(null);
        return new Counts(rowsRead, rowsRead - rejected, rejected, unmatchedRows, sum(files, ImportFile::getRecordsCreated),
                sum(files, ImportFile::getRecordsUpdated), sum(files, ImportFile::getRecordsUnchanged),
                sum(files, ImportFile::getRowsWithWarnings));
    }

    private static int sum(List<ImportFile> files, ToIntFunction<ImportFile> field) {
        return files.stream().mapToInt(field).sum();
    }
}
