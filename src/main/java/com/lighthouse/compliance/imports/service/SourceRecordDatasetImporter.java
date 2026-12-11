package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.AcceptedSourceRows;
import com.lighthouse.compliance.imports.domain.FilePeriod;
import com.lighthouse.compliance.imports.domain.MappedSourceRow;
import com.lighthouse.compliance.imports.domain.ParsedFile;
import com.lighthouse.compliance.imports.domain.RowDiagnostic;
import com.lighthouse.compliance.imports.domain.SourceRecordMapper;
import com.lighthouse.compliance.imports.entity.ImportFile;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SourceRecordDatasetImporter {

    private final SourceRecordImporter sourceRecordImporter;
    private final DatasetEventPublisher datasetEvents;

    ImportOutcome importFile(ImportFile file, ParsedFile parsed, RowHeartbeat heartbeat) {
        List<MappedSourceRow> mapped = parsed.rows().stream().map(row -> SourceRecordMapper.map(parsed.type(), row)).toList();
        AcceptedSourceRows accepted = AcceptedSourceRows.rejectingRepeatedKeys(mapped);
        UpsertResult upsert = sourceRecordImporter.importRows(file.getId(), parsed.type(), accepted.rows(), heartbeat);
        datasetEvents.publish(file, parsed.type(), accepted.rows());
        List<RowDiagnostic> diagnostics = new ArrayList<>(parsed.diagnostics());
        mapped.forEach(row -> diagnostics.addAll(row.diagnostics()));
        diagnostics.addAll(accepted.diagnostics());
        return new ImportOutcome(diagnostics, upsert, parsed.rows().size() - accepted.rows().size(), FilePeriod.none());
    }
}
