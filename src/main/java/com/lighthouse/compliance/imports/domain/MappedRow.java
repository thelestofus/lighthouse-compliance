package com.lighthouse.compliance.imports.domain;

import java.util.List;
import java.util.Optional;

public record MappedRow(int rowNumber, Optional<NormalizedActivity> activity, List<RowDiagnostic> diagnostics) {

    public boolean rejected() {
        return activity.isEmpty();
    }
}
