package com.lighthouse.compliance.views.controller;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.views.dto.TrainingViews.KpiTrace;
import com.lighthouse.compliance.views.service.KpiTraceService;
import com.lighthouse.compliance.views.service.ReportingPeriod;
import com.lighthouse.compliance.views.service.TraceScope;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/kpis")
@PreAuthorize("hasRole('TRAINING')")
public class KpiTraceController {

    private final KpiTraceService traces;

    @GetMapping("/{kpi}/trace")
    KpiTrace trace(@PathVariable @Size(max = 60) String kpi, @RequestParam(required = false) UUID scenarioId,
            @RequestParam(required = false) ScopeType scopeType, @RequestParam(required = false) @Size(max = 100) String scopeKey,
            @RequestParam(required = false) UUID personId,
            @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        TraceScope scope = personId == null ? TraceScope.of(scopeType, scopeKey) : TraceScope.ofPerson(personId);
        return traces.trace(kpi, scenarioId, scope, ReportingPeriod.of(from, to), PageRequest.of(page, size));
    }
}
