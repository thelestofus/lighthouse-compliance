package com.lighthouse.compliance.calculation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "scenario")
public class Scenario {

    public static final UUID BASELINE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String name;

    @Enumerated(EnumType.STRING)
    private ScenarioKind kind;

    private String parameters;

    @Column(name = "current_run_id")
    private UUID currentRunId;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "parameters_changed_by")
    private String parametersChangedBy;

    @Column(name = "parameters_changed_at")
    private Instant parametersChangedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    private long version;

    private Scenario(String name, String parameters, String createdBy, Instant now) {
        this.name = name;
        this.kind = ScenarioKind.SIMULATION;
        this.parameters = parameters;
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Scenario simulation(String name, String parameters, String createdBy, Instant now) {
        return new Scenario(name, parameters, createdBy, now);
    }

    public boolean isBaseline() {
        return kind == ScenarioKind.BASELINE;
    }

    public void changeParameters(String parameters, String changedBy, Instant now) {
        this.parameters = parameters;
        this.parametersChangedBy = changedBy;
        this.parametersChangedAt = now;
        this.updatedAt = now;
    }

    public void pointToRun(UUID runId, Instant now) {
        this.currentRunId = runId;
        this.updatedAt = now;
    }
}
