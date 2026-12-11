package com.lighthouse.compliance.views.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class TeamViews {

    private TeamViews() {
    }

    public record TeamRow(UUID id, String name, String jobTitle, String businessUnit, String employeeType, int overdueCount,
            BigDecimal overdueHours, int missingDurations, LocalDate oldestOverdue, LocalDate nextDue, String state) {
    }

    public record TeamSummary(BigDecimal totalOverdueHours, int obligationsWithoutDuration) {
    }

    public record TeamData(String manager, LocalDate referenceDate, TeamSummary summary, List<TeamRow> rows) {
    }

    public record RecoveryStep(Integer rank, String courseId, String title, String provider, LocalDate dueDate,
            BigDecimal durationHours) {
    }

    public record Obligation(UUID id, String courseId, String title, String kind, String provider, BigDecimal durationHours,
            LocalDate dueDate, LocalDate completedOn, Integer daysUntilDue, String deadlineOrigin, int windowDays, String state) {
    }

    public record Profile(String team, LocalDate entryDate, String manager) {
    }

    public record DueSoon(int count, Integer inDays) {
    }

    public record Headline(int overdue, DueSoon dueSoon, int shortestThree, BigDecimal shortestThreeHours) {
    }

    public record PersonDetailRecord(UUID personId, Profile profile, Headline headline, List<RecoveryStep> recoveryPlan,
            List<Obligation> obligations) {
    }
}
