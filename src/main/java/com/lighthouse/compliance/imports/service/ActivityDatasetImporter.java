package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.AcceptedRows;
import com.lighthouse.compliance.imports.domain.ActivityRowMapper;
import com.lighthouse.compliance.imports.domain.ActivityRowMappers;
import com.lighthouse.compliance.imports.domain.DiagnosticOutcomes;
import com.lighthouse.compliance.imports.domain.FileContext;
import com.lighthouse.compliance.imports.domain.FilePeriod;
import com.lighthouse.compliance.imports.domain.MappedRow;
import com.lighthouse.compliance.imports.domain.ParsedFile;
import com.lighthouse.compliance.imports.domain.RowDiagnostic;
import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.entity.ImportFile;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ActivityDatasetImporter {

    private final ActivityImporter activityImporter;
    private final ImportProperties properties;

    ImportOutcome importFile(ImportFile file, ParsedFile parsed, RowHeartbeat heartbeat) {
        var provider = parsed.type().activityProvider();
        FilePeriod period = FilePeriod.fromFileName(provider, file.getOriginalName());
        FileContext context = new FileContext(period, properties.ifcamMinutesComma());
        ActivityRowMapper mapper = ActivityRowMappers.forProvider(provider);
        List<MappedRow> mapped = parsed.rows().stream().map(row -> mapper.map(row, context)).toList();
        AcceptedRows accepted = AcceptedRows.separatingRepeatedKeys(mapped);
        UpsertResult upsert = activityImporter.importRows(file.getId(), provider, accepted.rows(), heartbeat);
        int rejected = (int) mapped.stream().filter(MappedRow::rejected).count();
        return new ImportOutcome(collectDiagnostics(parsed, period, mapped, accepted), upsert, rejected, period);
    }

    private List<RowDiagnostic> collectDiagnostics(ParsedFile parsed, FilePeriod period, List<MappedRow> mapped,
            AcceptedRows accepted) {
        List<RowDiagnostic> collected = new ArrayList<>(parsed.diagnostics());
        if (!period.known()) {
            collected.add(RowDiagnostic.fileLevel(Severity.INFO, "PERIOD_NOT_IN_FILE_NAME", DiagnosticOutcomes.PERIOD_UNKNOWN,
                    "The file name carries no period; the period is unknown."));
        }
        mapped.forEach(row -> collected.addAll(row.diagnostics()));
        collected.addAll(accepted.diagnostics());
        return collected;
    }
}
