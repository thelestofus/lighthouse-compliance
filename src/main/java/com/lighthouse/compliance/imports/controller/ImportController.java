package com.lighthouse.compliance.imports.controller;

import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchSummary;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchView;
import com.lighthouse.compliance.imports.dto.ImportViews.DiagnosticView;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.imports.dto.ImportViews.UnmatchedRowView;
import com.lighthouse.compliance.imports.service.ImportQueryService;
import com.lighthouse.compliance.imports.service.ImportService;
import com.lighthouse.compliance.platform.security.CurrentUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/imports")
@PreAuthorize("hasRole('TRAINING')")
public class ImportController {

    private final ImportService imports;
    private final ImportQueryService queries;
    private final CurrentUser currentUser;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<BatchView> start(@RequestPart("files") List<MultipartFile> files) {
        BatchView batch = imports.start(currentUser.require(), MultipartUploads.toUploadedFiles(files));
        return ResponseEntity.accepted().location(URI.create("/api/compliance/imports/" + batch.id())).body(batch);
    }

    @GetMapping
    Page<BatchSummary> batches(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return queries.batches(page, size);
    }

    @GetMapping("/{batchId}")
    BatchView batch(@PathVariable UUID batchId) {
        return queries.batch(batchId);
    }

    @GetMapping("/{batchId}/diagnostics")
    Page<DiagnosticView> diagnostics(@PathVariable UUID batchId, @RequestParam(required = false) UUID fileId,
            @RequestParam(required = false) Severity severity, @RequestParam(required = false) String code,
            @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return queries.diagnostics(batchId, fileId, severity, code, page, size);
    }

    @GetMapping("/{batchId}/unmatched")
    Page<UnmatchedRowView> unmatched(@PathVariable UUID batchId, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return queries.unmatched(batchId, page, size);
    }
}
