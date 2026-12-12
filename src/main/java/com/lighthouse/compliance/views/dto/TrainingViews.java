package com.lighthouse.compliance.views.dto;

import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TrainingViews {

    private TrainingViews() {
    }

    public record DateRange(LocalDate from, LocalDate to) {
    }

    public record EvidenceRow(String label, BigDecimal value, int digits) {
    }

    public record DashboardKpi(String key, String kpi, String unit, BigDecimal value, List<EvidenceRow> rows) {
    }

    public record CourseRateRange(BigDecimal from, BigDecimal to) {
    }

    public record ObligationsSummary(BigDecimal rate, long count, long total, CourseRateRange courseRate) {
    }

    public record ComplianceHeadline(BigDecimal rate, long people, long population, BigDecimal hoursToClear, long nonCompliant,
            long atRisk, long compliant, long unresolved, ObligationsSummary obligations) {
    }

    public record TrainingStatusCounts(long completed, long inProgress, long notStarted, long missingHours) {
    }

    public record DashboardScopeData(ComplianceHeadline headline, TrainingStatusCounts status, List<DashboardKpi> kpis) {
    }

    public record BusinessUnitRow(String id, String name, long activePeople, BigDecimal compliantRate, long compliant,
            long determinable, BigDecimal hoursToClear, BigDecimal hoursPerNonCompliant) {
    }

    public record DashboardCoverage(LocalDate ifcamExtract, DateRange linkedin, String pluralsight) {
    }

    public record DashboardData(UUID runId, LocalDate referenceDate, DateRange interval, DateRange reportingInterval,
            DashboardCoverage coverage,
            Map<String, DashboardScopeData> scopes, List<BusinessUnitRow> businessUnits) {
    }

    public record PersonRow(UUID id, String name, String jobTitle, String businessUnit, String category, String state,
            int obligations, int nonCompliant, int atRisk, int compliant) {
    }

    public record PersonDetail(PersonRow person, LocalDate referenceDate, TeamViews.PersonDetailRecord detail) {
    }

    public record TraceRecord(String type, UUID id, UUID personId, String courseId, String status, Boolean inNumerator,
            BigDecimal hours, LocalDate date, List<ActivitySource> sources) {
    }

    public record KpiTrace(String kpi, String scopeType, String scopeKey, UUID runId, BigDecimal value, Long numerator,
            Long denominator, Page<TraceRecord> records) {
    }

    public record AuditEntry(UUID id, LocalDate date, String time, String actor, String role, String eventType,
            String event, String targetType, String targetId, String outcome, String before, String after, String sourceFile,
            String sourceRow, String period, Map<String, String> details) {
    }

    public record AuditData(LocalDate referenceDate, List<AuditEntry> entries, int page, int size, long totalItems, int totalPages) {
    }
}
