package com.lighthouse.compliance.imports.domain;

import java.util.List;

public record ParsedFile(DatasetType type, List<String> header, List<CsvRow> rows, List<RowDiagnostic> diagnostics) {
}
