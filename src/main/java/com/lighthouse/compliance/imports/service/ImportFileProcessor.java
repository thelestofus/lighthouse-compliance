package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.DiagnosticOutcomes;
import com.lighthouse.compliance.imports.domain.DirectorySpec;
import com.lighthouse.compliance.imports.domain.FilePeriod;
import com.lighthouse.compliance.imports.domain.FileRejectedException;
import com.lighthouse.compliance.imports.domain.ParsedFile;
import com.lighthouse.compliance.imports.domain.ProcessingCounts;
import com.lighthouse.compliance.imports.domain.RowDiagnostic;
import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.domain.TabularFileReader;
import com.lighthouse.compliance.imports.entity.ImportDiagnostic;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.ImportDiagnosticRepository;
import com.lighthouse.compliance.imports.repository.ImportFileContentRepository;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportFileProcessor {

    private final ImportFileRepository files;
    private final ImportFileContentRepository contents;
    private final ImportDiagnosticRepository diagnostics;
    private final ActivityDatasetImporter activityDatasets;
    private final SourceRecordDatasetImporter sourceRecordDatasets;
    private final Clock clock;

    @Transactional
    public void process(UUID fileId) {
        Instant started = clock.instant();
        ImportFile file = files.findById(fileId).orElseThrow(() -> new IllegalStateException("Import file disappeared"));
        byte[] content = contents.findById(fileId).orElseThrow(() -> new IllegalStateException("Import content missing")).getContent();
        try {
            importRows(file, TabularFileReader.read(content), started);
        } catch (FileRejectedException exception) {
            reject(file, exception, started);
        }
    }

    private void importRows(ImportFile file, ParsedFile parsed, Instant started) {
        ImportOutcome outcome = importDataset(file, parsed);
        diagnostics.saveAll(outcome.diagnostics().stream().map(diagnostic -> new ImportDiagnostic(file.getId(), diagnostic)).toList());
        UpsertResult upsert = outcome.upsert();
        ProcessingCounts counts = new ProcessingCounts(parsed.rows().size(), upsert.created(), upsert.updated(),
                upsert.unchanged(), outcome.rejected(), rowsWithWarnings(outcome.diagnostics()));
        file.markProcessed(parsed.type(), outcome.period(), counts, clock.instant());
        logProcessed(file, parsed, counts, started);
    }

    private ImportOutcome importDataset(ImportFile file, ParsedFile parsed) {
        return switch (parsed.type().mode()) {
            case ACTIVITY -> activityDatasets.importFile(file, parsed);
            case SNAPSHOT, APPEND -> sourceRecordDatasets.importFile(file, parsed);
            case SPEC -> new ImportOutcome(List.of(DirectorySpec.verify(parsed.header())), new UpsertResult(0, 0, 0),
                    0, FilePeriod.none());
        };
    }

    private void reject(ImportFile file, FileRejectedException exception, Instant started) {
        diagnostics.save(new ImportDiagnostic(file.getId(), RowDiagnostic.fileLevel(
                Severity.ERROR, exception.code(), DiagnosticOutcomes.FILE_REJECTED, exception.getMessage())));
        file.markRejected(clock.instant());
        log.atWarn()
                .addKeyValue("operation", "import.file")
                .addKeyValue("outcome", "rejected")
                .addKeyValue("batchId", file.getBatchId())
                .addKeyValue("fileId", file.getId())
                .addKeyValue("reason", exception.code())
                .addKeyValue("errorClass", exception.getClass().getSimpleName())
                .addKeyValue("durationMs", elapsedMillis(started))
                .log("import.file.processed");
    }

    private void logProcessed(ImportFile file, ParsedFile parsed, ProcessingCounts counts, Instant started) {
        log.atInfo()
                .addKeyValue("operation", "import.file")
                .addKeyValue("outcome", "success")
                .addKeyValue("batchId", file.getBatchId())
                .addKeyValue("fileId", file.getId())
                .addKeyValue("datasetType", parsed.type())
                .addKeyValue("rowsRead", counts.rowsRead())
                .addKeyValue("recordsCreated", counts.created())
                .addKeyValue("recordsUpdated", counts.updated())
                .addKeyValue("recordsUnchanged", counts.unchanged())
                .addKeyValue("rowsRejected", counts.rejected())
                .addKeyValue("rowsWithWarnings", counts.rowsWithWarnings())
                .addKeyValue("durationMs", elapsedMillis(started))
                .log("import.file.processed");
    }

    private static int rowsWithWarnings(List<RowDiagnostic> collected) {
        return (int) collected.stream()
                .filter(diagnostic -> diagnostic.severity() == Severity.WARNING && diagnostic.rowNumber() != null)
                .map(RowDiagnostic::rowNumber)
                .distinct()
                .count();
    }

    private long elapsedMillis(Instant started) {
        return Duration.between(started, clock.instant()).toMillis();
    }
}
