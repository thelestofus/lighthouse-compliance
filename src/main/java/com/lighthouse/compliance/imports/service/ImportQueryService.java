package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.calculation.service.UnmatchedCountService;
import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchSummary;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchView;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticCounts;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticView;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.DiagnosticRow;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ImportDiagnosticRepository;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportQueryService {

    private final ImportBatchRepository batches;
    private final ImportFileRepository files;
    private final ImportDiagnosticRepository diagnostics;
    private final ImportViewMapper mapper;
    private final UnmatchedCountService unmatchedCounts;

    @Transactional(readOnly = true)
    public ImportViews.Page<BatchSummary> batches(int page, int size) {
        Page<ImportBatch> found = batches.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        List<ImportFile> pageFiles = files.findByBatchIdInOrderByPosition(found.map(ImportBatch::getId).getContent());
        Map<UUID, List<ImportFile>> filesByBatch = pageFiles.stream().collect(Collectors.groupingBy(ImportFile::getBatchId));
        Optional<Map<UUID, Integer>> unmatched = unmatchedCounts.byFile(pageFiles.stream().map(ImportFile::getId).toList());
        List<BatchSummary> summaries = found.map(
                batch -> mapper.batchSummary(batch, filesByBatch.getOrDefault(batch.getId(), List.of()), unmatched)).getContent();
        logRead("import.batches", summaries.size());
        return mapper.page(found, summaries);
    }

    @Transactional(readOnly = true)
    public BatchView batch(UUID batchId) {
        ImportBatch batch = requireBatch(batchId);
        List<ImportFile> batchFiles = files.findByBatchIdOrderByPosition(batchId);
        logRead("import.batch", batchFiles.size());
        return mapper.batchView(batch, batchFiles, diagnosticCounts(batchFiles),
                unmatchedCounts.byFile(batchFiles.stream().map(ImportFile::getId).toList()));
    }

    @Transactional(readOnly = true)
    public ImportViews.Page<DiagnosticView> diagnostics(UUID batchId, UUID fileId, Severity severity, String code, int page,
            int size) {
        requireBatch(batchId);
        if (fileId != null && !files.existsByIdAndBatchId(fileId, batchId)) {
            throw ApiException.notFound("Import file not found in this batch.");
        }
        Page<DiagnosticRow> found = diagnostics.search(batchId, fileId, severity, code, PageRequest.of(page, size));
        logRead("import.diagnostics", found.getNumberOfElements());
        return mapper.page(found, found.map(mapper::diagnosticView).getContent());
    }

    private void logRead(String operation, int count) {
        log.atDebug()
                .addKeyValue("operation", operation)
                .addKeyValue("outcome", "success")
                .addKeyValue("count", count)
                .log("import.read");
    }

    private ImportBatch requireBatch(UUID batchId) {
        return batches.findById(batchId).orElseThrow(() -> ApiException.notFound("Import batch not found."));
    }

    private Map<UUID, DiagnosticCounts> diagnosticCounts(List<ImportFile> batchFiles) {
        return mapper.diagnosticCounts(diagnostics.countBySeverity(batchFiles.stream().map(ImportFile::getId).toList()));
    }
}
