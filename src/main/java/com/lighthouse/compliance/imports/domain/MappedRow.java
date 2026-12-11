package com.lighthouse.compliance.imports.domain;

import java.util.List;
import java.util.Optional;

public record MappedRow(int rowNumber, Optional<NormalizedActivity> activity, List<RowDiagnostic> diagnostics) {

    public boolean rejected() {
        return activity.isEmpty();
    }

    public boolean hasWarnings() {
        return diagnostics.stream().anyMatch(diagnostic -> diagnostic.severity() == Severity.WARNING);
    }
}
