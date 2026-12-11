package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.FilePeriod;
import com.lighthouse.compliance.imports.domain.RowDiagnostic;
import java.util.List;

record ImportOutcome(List<RowDiagnostic> diagnostics, UpsertResult upsert, int rejected, FilePeriod period) {
}
