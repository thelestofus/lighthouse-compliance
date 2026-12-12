package com.lighthouse.compliance.ifcam.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class IfcamViews {

    private IfcamViews() {
    }

    public record SyncRequest(UUID scenarioId) {
    }

    public record Downloads(String directory, String changeReport) {
    }

    public record SyncSummary(UUID id, UUID scenarioId, LocalDate referenceDate, String status, int kept, int added, int removed,
            int exceptions, int fieldChanges, int quarantined, int modifiedRecords, Map<String, Integer> changesByField,
            Map<String, Integer> causes, Map<String, Integer> normalization, Downloads downloads, String createdBy,
            Instant createdAt) {
    }

    public record ChangeView(String externalId, String type, String field, String before, String after, String cause) {
    }

    public record ChangeItem(int changeOrder, String externalId, String action, String field, String before, String after, String cause,
            String movementId, String sourceFile, Integer sourceRow) {
    }

    public record ExceptionView(String externalId, String code, String field, String detail) {
    }

    public record SyncDetail(SyncSummary summary, List<ChangeView> changes, List<ExceptionView> exceptionList) {
    }
}
