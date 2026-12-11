package com.lighthouse.compliance.calculation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "calculation_run")
public class CalculationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scenario_id")
    private UUID scenarioId;

    @Column(name = "reference_date")
    private LocalDate referenceDate;

    private String parameters;

    @Enumerated(EnumType.STRING)
    private RunStatus status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "correlation_id")
    private String correlationId;

    private String counts;

    @Builder
    private CalculationRun(UUID scenarioId, LocalDate referenceDate, String parameters, RunStatus status, Instant startedAt,
            Instant finishedAt, String correlationId) {
        this.scenarioId = scenarioId;
        this.referenceDate = referenceDate;
        this.parameters = parameters;
        this.status = status;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.correlationId = correlationId;
    }

    public void complete(String counts, Instant now) {
        this.status = RunStatus.COMPLETED;
        this.counts = counts;
        this.finishedAt = now;
    }
}
