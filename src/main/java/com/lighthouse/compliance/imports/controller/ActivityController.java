package com.lighthouse.compliance.imports.controller;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySummary;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivityView;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.imports.service.ActivityService;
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
@RequestMapping("/api/compliance/activities")
@PreAuthorize("hasRole('TRAINING')")
public class ActivityController {

    private final ActivityService activities;

    @GetMapping("/summary")
    ActivitySummary summary() {
        return activities.summary();
    }

    @GetMapping
    Page<ActivityView> activities(@RequestParam(required = false) ActivityProvider provider,
            @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return activities.activities(Optional.ofNullable(provider), page, size);
    }
}
