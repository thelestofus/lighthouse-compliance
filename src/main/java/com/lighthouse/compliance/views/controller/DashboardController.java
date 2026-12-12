package com.lighthouse.compliance.views.controller;

import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardData;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonDetail;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonRow;
import com.lighthouse.compliance.views.service.DashboardFilter;
import com.lighthouse.compliance.views.service.DashboardService;
import com.lighthouse.compliance.views.service.PeopleService;
import com.lighthouse.compliance.views.service.ReportingPeriod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance")
@PreAuthorize("hasRole('TRAINING')")
public class DashboardController {

    private final DashboardService dashboard;
    private final PeopleService people;

    @GetMapping("/dashboard")
    DashboardData dashboard(@RequestParam(required = false) UUID scenarioId,
            @RequestParam(required = false) @Size(max = 100) String bu,
            @RequestParam(required = false) @Size(max = 100) String category,
            @RequestParam(required = false) UUID personId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return dashboard.dashboard(scenarioId, DashboardFilter.of(bu, category, personId, ReportingPeriod.of(from, to)));
    }

    @GetMapping("/people")
    Page<PersonRow> people(@RequestParam(required = false) UUID scenarioId,
            @RequestParam(required = false) @Size(max = 100) String bu,
            @RequestParam(required = false) PersonState state,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return people.people(scenarioId, bu, state, q, page, size);
    }

    @GetMapping("/people/{personId}")
    PersonDetail person(@PathVariable UUID personId, @RequestParam(required = false) UUID scenarioId) {
        return people.person(scenarioId, personId);
    }
}
