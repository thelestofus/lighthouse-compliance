package com.lighthouse.compliance.imports.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record AcceptedRows(List<AcceptedRow> rows, List<RowDiagnostic> diagnostics) {

    public static AcceptedRows separatingRepeatedKeys(List<MappedRow> mapped) {
        Map<String, Integer> occurrences = new HashMap<>();
        List<AcceptedRow> rows = new ArrayList<>();
        List<RowDiagnostic> diagnostics = new ArrayList<>();
        for (MappedRow row : mapped) {
            if (row.activity().isEmpty()) {
                continue;
            }
            NormalizedActivity activity = row.activity().get();
            int occurrence = occurrences.merge(activity.naturalKey(), 1, Integer::sum);
            if (occurrence == 1) {
                rows.add(new AcceptedRow(row.rowNumber(), activity));
                continue;
            }
            rows.add(new AcceptedRow(row.rowNumber(), activity.withNaturalKey(activity.naturalKey() + "#" + occurrence)));
            diagnostics.add(new RowDiagnostic(row.rowNumber(), Severity.INFO, "REPEATED_KEY_IN_FILE", null,
                    "The natural key appears " + occurrence + " times in the file; the row is kept as its own attempt.",
                    null, DiagnosticOutcomes.KEPT_AS_SEPARATE_ATTEMPT));
        }
        return new AcceptedRows(rows, diagnostics);
    }
}
