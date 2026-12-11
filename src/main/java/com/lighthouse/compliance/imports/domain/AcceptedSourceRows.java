package com.lighthouse.compliance.imports.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record AcceptedSourceRows(List<AcceptedSourceRow> rows, List<RowDiagnostic> diagnostics) {

    public static AcceptedSourceRows rejectingRepeatedKeys(List<MappedSourceRow> mapped) {
        Set<String> seen = new HashSet<>();
        List<AcceptedSourceRow> rows = new ArrayList<>();
        List<RowDiagnostic> diagnostics = new ArrayList<>();
        for (MappedSourceRow row : mapped) {
            if (row.record().isEmpty()) {
                continue;
            }
            SourceRecordData record = row.record().get();
            if (seen.add(record.naturalKey())) {
                rows.add(new AcceptedSourceRow(row.rowNumber(), record));
                continue;
            }
            diagnostics.add(new RowDiagnostic(row.rowNumber(), Severity.ERROR, "DUPLICATE_KEY", null,
                    "The natural key already appears earlier in the file; the first row is kept.", null,
                    DiagnosticOutcomes.ROW_REJECTED));
        }
        return new AcceptedSourceRows(rows, diagnostics);
    }
}
