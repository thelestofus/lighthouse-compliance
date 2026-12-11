package com.lighthouse.compliance.imports.controller;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.imports.dto.ImportViews.SourceRecordView;
import com.lighthouse.compliance.imports.service.SourceRecordService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/source-records")
@PreAuthorize("hasRole('TRAINING')")
public class SourceRecordController {

    private final SourceRecordService sourceRecords;

    @GetMapping
    Page<SourceRecordView> sourceRecords(@RequestParam(required = false) DatasetType datasetType,
            @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return sourceRecords.sourceRecords(Optional.ofNullable(datasetType), page, size);
    }
}
