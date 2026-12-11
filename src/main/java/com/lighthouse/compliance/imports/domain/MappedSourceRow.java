package com.lighthouse.compliance.imports.domain;

import java.util.List;
import java.util.Optional;

public record MappedSourceRow(int rowNumber, Optional<SourceRecordData> record, List<RowDiagnostic> diagnostics) {
}
