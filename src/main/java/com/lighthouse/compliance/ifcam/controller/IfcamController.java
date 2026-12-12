package com.lighthouse.compliance.ifcam.controller;

import com.lighthouse.compliance.ifcam.dto.IfcamViews.ChangeItem;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncDetail;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncRequest;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncSummary;
import com.lighthouse.compliance.ifcam.service.IfcamSyncQueries;
import com.lighthouse.compliance.ifcam.service.IfcamSyncService;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.platform.security.CurrentUser;
import com.lighthouse.compliance.platform.web.CsvResponses;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/ifcam/syncs")
@PreAuthorize("hasRole('TRAINING')")
public class IfcamController {

    private final IfcamSyncService syncs;
    private final IfcamSyncQueries queries;
    private final CurrentUser currentUser;

    @PostMapping
    SyncSummary run(@RequestBody(required = false) SyncRequest request) {
        return syncs.run(currentUser.require(), request == null ? null : request.scenarioId());
    }

    @GetMapping
    Page<SyncSummary> list(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return queries.list(page, size);
    }

    @GetMapping("/{syncId}")
    SyncDetail get(@PathVariable UUID syncId) {
        return queries.get(syncId);
    }

    @GetMapping("/{syncId}/changes")
    Page<ChangeItem> changes(@PathVariable UUID syncId, @RequestParam(required = false) @Size(max = 200) String externalId,
            @RequestParam(required = false) @Size(max = 200) String field, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return queries.changes(syncId, externalId, field, page, size);
    }

    @GetMapping("/{syncId}/directory.csv")
    ResponseEntity<byte[]> directory(@PathVariable UUID syncId) {
        return CsvResponses.attachment(queries.directory(syncId), "directory.csv");
    }

    @GetMapping("/{syncId}/change-report.csv")
    ResponseEntity<byte[]> changeReport(@PathVariable UUID syncId) {
        return CsvResponses.attachment(queries.changeReport(syncId), "change-report.csv");
    }
}
