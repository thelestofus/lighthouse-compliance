package com.lighthouse.compliance.calculation.dto;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public final class CalculationViews {

    private CalculationViews() {
    }

    public record CreateScenarioRequest(@NotBlank @Size(max = 120) String name) {
    }

    public record RateView(long numerator, long denominator, BigDecimal value) {
    }

    public record PopulationCounts(int people, int active) {
    }

    public record ObligationCounts(int total, Map<String, Integer> byStatus) {
    }

    public record PersonCounts(Map<String, Integer> byState) {
    }

    public record RunRates(RateView obligation, RateView employee) {
    }

    public record RunStats(PopulationCounts population, ObligationCounts obligations, PersonCounts people, RunRates rates) {
    }

    public record RunSummary(UUID runId, UUID scenarioId, LocalDate referenceDate, String status, Instant startedAt,
            Instant finishedAt, PopulationCounts population, ObligationCounts obligations, PersonCounts people, RunRates rates) {
    }

    public record ScenarioView(UUID id, String name, String kind, ScenarioParameters parameters, UUID currentRunId,
            String createdBy, Instant createdAt, Instant updatedAt, RunSummary currentRun,
            String parametersChangedBy, Instant parametersChangedAt) {
    }
}
