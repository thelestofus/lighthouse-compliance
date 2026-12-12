package com.lighthouse.compliance.aiquality.controller;

import com.lighthouse.compliance.aiquality.dto.AiQualityViews.RunRequest;
import com.lighthouse.compliance.aiquality.dto.AiQualityViews.RunView;
import com.lighthouse.compliance.aiquality.service.AiQualityRunService;
import com.lighthouse.compliance.platform.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/ai-quality/runs")
@PreAuthorize("hasRole('ADMIN')")
public class AiQualityController {

    private final AiQualityRunService runs;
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
}
