package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.calculation.repository.UnmatchedSourceRow;
import com.lighthouse.compliance.calculation.service.UnmatchedRowService;
import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchSummary;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchView;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticCounts;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticView;
import com.lighthouse.compliance.imports.dto.ImportViews.UnmatchedRowView;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.DiagnosticRow;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ImportDiagnosticRepository;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.logging.ReadLog;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ImportQueryService {

    private final ImportBatchRepository batches;
    private final ImportFileRepository files;
    private final ImportDiagnosticRepository diagnostics;
    private final ImportViewMapper mapper;
    private final UnmatchedRowService unmatchedRows;

    @Transactional(readOnly = true)
    public ImportViews.Page<BatchSummary> batches(int page, int size) {
        Page<ImportBatch> found = batches.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        List<ImportFile> pageFiles = files.findByBatchIdInOrderByPosition(found.map(ImportBatch::getId).getContent());
        Map<UUID, List<ImportFile>> filesByBatch = pageFiles.stream().collect(Collectors.groupingBy(ImportFile::getBatchId));
        Optional<Map<UUID, Integer>> unmatched = unmatchedRows.byFile(pageFiles.stream().map(ImportFile::getId).toList());
        List<BatchSummary> summaries = found.map(
                batch -> mapper.batchSummary(batch, filesByBatch.getOrDefault(batch.getId(), List.of()), unmatched)).getContent();
        ReadLog.success("import.batches", summaries.size());
        return mapper.page(found, summaries);
    }

    @Transactional(readOnly = true)
    public BatchView batch(UUID batchId) {
        ImportBatch batch = requireBatch(batchId);
        List<ImportFile> batchFiles = files.findByBatchIdOrderByPosition(batchId);
        ReadLog.success("import.batch", batchFiles.size());
        return mapper.batchView(batch, batchFiles, diagnosticCounts(batchFiles),
                unmatchedRows.byFile(batchFiles.stream().map(ImportFile::getId).toList()));
    }

    @Transactional(readOnly = true)
    public ImportViews.Page<DiagnosticView> diagnostics(UUID batchId, UUID fileId, Severity severity, String code, int page,
            int size) {
        requireBatch(batchId);
        if (fileId != null && !files.existsByIdAndBatchId(fileId, batchId)) {
            throw ApiException.notFound("Import file not found in this batch.");
        }
        Page<DiagnosticRow> found = diagnostics.search(batchId, fileId, severity, code, PageRequest.of(page, size));
        ReadLog.success("import.diagnostics", found.getNumberOfElements());
        return mapper.page(found, found.map(mapper::diagnosticView).getContent());
    }

    @Transactional(readOnly = true)
    public ImportViews.Page<UnmatchedRowView> unmatched(UUID batchId, int page, int size) {
        requireBatch(batchId);
        List<UUID> fileIds = files.findByBatchIdOrderByPosition(batchId).stream().map(ImportFile::getId).toList();
        Page<UnmatchedSourceRow> found = unmatchedRows.rows(fileIds, PageRequest.of(page, size));
        ReadLog.success("import.unmatched", found.getNumberOfElements());
        return mapper.page(found, found.map(mapper::unmatchedRowView).getContent());
    }

    private ImportBatch requireBatch(UUID batchId) {
        return batches.findById(batchId).orElseThrow(() -> ApiException.notFound("Import batch not found."));
    }

    private Map<UUID, DiagnosticCounts> diagnosticCounts(List<ImportFile> batchFiles) {
        return mapper.diagnosticCounts(diagnostics.countBySeverity(batchFiles.stream().map(ImportFile::getId).toList()));
    }
}
