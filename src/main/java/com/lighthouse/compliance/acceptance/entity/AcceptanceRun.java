package com.lighthouse.compliance.acceptance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "acceptance_run")
public class AcceptanceRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "executed_at")
    private Instant executedAt;

    private String environment;

    @Column(name = "recorded_by")
    private String recordedBy;

    @Column(name = "created_at")
    private Instant createdAt;

    public AcceptanceRun(Instant executedAt, String environment, String recordedBy, Instant createdAt) {
        this.executedAt = executedAt;
        this.environment = environment;
        this.recordedBy = recordedBy;
        this.createdAt = createdAt;
    }
}
