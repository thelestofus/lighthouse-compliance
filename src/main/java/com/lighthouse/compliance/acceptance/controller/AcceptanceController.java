package com.lighthouse.compliance.acceptance.controller;

import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.Report;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunRequest;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunView;
import com.lighthouse.compliance.acceptance.service.AcceptanceReportService;
import com.lighthouse.compliance.acceptance.service.AcceptanceRunService;
import com.lighthouse.compliance.platform.security.CurrentUser;
import com.lighthouse.compliance.platform.web.CsvResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/acceptance/runs")
@PreAuthorize("hasRole('TRAINING')")
public class AcceptanceController {

    private final AcceptanceRunService runs;
    private final AcceptanceReportService reports;
    private final CurrentUser currentUser;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RunView record(@Valid @RequestBody RunRequest request) {
        return runs.record(currentUser.require(), request);
    }

    @GetMapping("/latest")
    RunView latest() {
        return runs.latest();
    }

    @GetMapping("/latest/report.csv")
    ResponseEntity<byte[]> report() {
        Report report = reports.latest();
        return CsvResponses.attachment(report.content(), report.filename());
    }
}
