package com.lighthouse.compliance.imports.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ImportViews {

    private ImportViews() {
    }

    public record Counts(int rowsRead, int accepted, int rejected, Integer unmatched, int added, int updated, int skipped,
            int rowsWithWarnings) {
    }

    public record DiagnosticCounts(int error, int warning, int info) {
    }

    public record FileView(UUID id, int position, String fileName, String datasetType, String datasetKind,
            LocalDate periodStart, LocalDate periodEnd, long sizeBytes, String sha256, String status, Instant processedAt,
            Counts counts, DiagnosticCounts diagnostics) {
    }

    public record BatchSummary(UUID id, String status, String requestedBy, Instant createdAt, Instant finishedAt,
            int filesTotal, int filesProcessed, Counts totals) {
    }

    public record BatchView(UUID id, String status, String requestedBy, Instant createdAt, Instant startedAt,
            Instant finishedAt, int filesTotal, int filesProcessed, Counts totals, String failure, List<FileView> files) {
    }

    public record DiagnosticView(long id, UUID fileId, String fileName, Integer rowNumber, String severity, String code,
            String column, String rawValue, String outcome, String detail) {
    }

    public record UnmatchedRowView(UUID fileId, String fileName, int rowNumber, String status, String provider,
            String sourceEmail, String contentId, String contentName, LocalDate activityDate, BigDecimal observedHours,
            boolean completed) {
    }

    public record Page<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

        public static <T> Page<T> of(List<T> items, int page, int size, long totalItems) {
            return new Page<>(items, page, size, totalItems, (int) ((totalItems + size - 1) / size));
        }
    }

    public record ProviderSummary(String provider, long activities, long completed, long people,
            BigDecimal observedHours, long activitiesWithoutHours, long sourceRows, Instant lastImportedAt) {
    }

    public record ActivitySummary(List<ProviderSummary> providers) {
    }

    public record ActivitySource(UUID batchId, UUID fileId, String fileName, int rowNumber, String outcome) {
    }

    public record SourceRecordView(UUID id, String datasetType, String naturalKey, Map<String, String> values,
            boolean presentInLatest, List<ActivitySource> sources) {
    }

    public record ActivityView(UUID id, String provider, String sourcePersonRef, String sourceEmail, String contentId,
            String contentName, String contentType, boolean completed, LocalDate completedOn, BigDecimal progressPercent,
            BigDecimal observedHours, BigDecimal estimatedHours, LocalDate activityDate, String identityStatus,
            List<ActivitySource> sources) {
    }
}
