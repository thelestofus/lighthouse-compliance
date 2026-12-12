package com.lighthouse.compliance.views.dto;

import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class EmployeeViews {

    private EmployeeViews() {
    }

    public record StartCourse(String courseId, String title, BigDecimal durationHours, Integer catalogueRow) {
    }

    public record NextCourse(String courseId, String title, String trainingStatus, LocalDate due, boolean overdue, String state) {
    }

    public record DeadlineEvidence(LocalDate entryDate, LocalDate due, Integer initialDays, Integer hrRow, String mappingFile) {
    }

    public record EmployeeHome(LocalDate referenceDate, String status, int overdueCount, List<StartCourse> start,
            List<NextCourse> next, DeadlineEvidence deadline, String catalogueFile) {
    }

    public record PersonContext(String role, String person, String manager, LocalDate referenceDate) {
    }

    public record TrainingSummary(int completed, int total, int overdue, int dueSoon, Integer dueSoonDays) {
    }

    public record TodoTraining(String id, String title, String provider, String trainingStatus, LocalDate due, String origin,
            int windowDays, BigDecimal durationHours, String state, String evidenceId) {
    }

    public record CompletedTraining(String id, String title, String provider, LocalDate completedOn, LocalDate due,
            BigDecimal durationHours, String state, String evidenceId) {
    }

    public record Evidence(String id, String courseId, LocalDate referenceDate, LocalDate due, String origin, int windowDays,
            LocalDate completedOn, List<ActivitySource> activity, ActivitySource catalogue) {
    }

    public record EmployeeObligations(PersonContext context, TrainingSummary summary, List<TodoTraining> todo,
            List<CompletedTraining> completed, List<Evidence> evidence) {
    }

    public record PlatformActivity(String provider, long records, LocalDate lastActivityOn, BigDecimal hours) {
    }
}
