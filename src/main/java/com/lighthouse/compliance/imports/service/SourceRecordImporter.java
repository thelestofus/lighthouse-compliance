package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.AcceptedSourceRow;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.domain.ImportMode;
import com.lighthouse.compliance.imports.entity.SourceOutcome;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.entity.SourceRecordRow;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRowRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SourceRecordImporter {

    private static final int KEY_CHUNK_SIZE = 1000;

    private final SourceRecordRepository records;
    private final SourceRecordRowRepository recordRows;
    private final Clock clock;

    UpsertResult importRows(UUID fileId, DatasetType type, List<AcceptedSourceRow> rows, RowHeartbeat heartbeat) {
        Map<String, SourceRecord> existing = loadExisting(type, rows);
        Instant now = clock.instant();
        List<AppliedRow> applied = rows.stream()
                .map(row -> applyRow(fileId, type, row, existing.get(row.record().naturalKey()), now, heartbeat))
                .toList();
        records.saveAllAndFlush(applied.stream().map(AppliedRow::record).toList());
        recordRows.saveAll(applied.stream()
                .map(row -> new SourceRecordRow(fileId, row.rowNumber(), row.record().getId(), row.outcome()))
                .toList());
        if (type.mode() == ImportMode.SNAPSHOT) {
            markMissingAsAbsent(type, rows);
        }
        return new UpsertResult(count(applied, SourceOutcome.CREATED), count(applied, SourceOutcome.UPDATED),
                count(applied, SourceOutcome.UNCHANGED));
    }

    private Map<String, SourceRecord> loadExisting(DatasetType type, List<AcceptedSourceRow> rows) {
        List<String> keys = rows.stream().map(row -> row.record().naturalKey()).toList();
        Map<String, SourceRecord> existing = new HashMap<>();
        for (int from = 0; from < keys.size(); from += KEY_CHUNK_SIZE) {
            List<String> chunk = keys.subList(from, Math.min(from + KEY_CHUNK_SIZE, keys.size()));
            records.findByDatasetTypeAndNaturalKeyIn(type, chunk).forEach(record -> existing.put(record.getNaturalKey(), record));
        }
        return existing;
    }

    private AppliedRow applyRow(UUID fileId, DatasetType type, AcceptedSourceRow row, SourceRecord current, Instant now,
            RowHeartbeat heartbeat) {
        heartbeat.rowProcessed();
        if (current == null) {
            return new AppliedRow(row.rowNumber(), SourceRecord.create(type, row.record(), fileId, row.rowNumber(), now),
                    SourceOutcome.CREATED);
        }
        if (current.getContentHash().equals(row.record().contentHash())) {
            current.confirmPresent(row.rowNumber());
            return new AppliedRow(row.rowNumber(), current, SourceOutcome.UNCHANGED);
        }
        current.apply(row.record(), fileId, row.rowNumber(), now);
        return new AppliedRow(row.rowNumber(), current, SourceOutcome.UPDATED);
    }

    private void markMissingAsAbsent(DatasetType type, List<AcceptedSourceRow> rows) {
        Set<String> keysInFile = rows.stream().map(row -> row.record().naturalKey()).collect(Collectors.toSet());
        records.findByDatasetTypeAndPresentInLatestTrue(type).stream()
                .filter(record -> !keysInFile.contains(record.getNaturalKey()))
                .forEach(SourceRecord::markAbsent);
    }

    private static int count(List<AppliedRow> applied, SourceOutcome outcome) {
        return (int) applied.stream().filter(row -> row.outcome() == outcome).count();
    }

    private record AppliedRow(int rowNumber, SourceRecord record, SourceOutcome outcome) {
    }
}
