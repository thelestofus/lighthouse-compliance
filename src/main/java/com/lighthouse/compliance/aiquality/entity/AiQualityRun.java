package com.lighthouse.compliance.aiquality.entity;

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
@Table(name = "ai_quality_run")
public class AiQualityRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "executed_at")
    private Instant executedAt;

    private String mode;
    private String environment;

    @Column(name = "recorded_by")
    private String recordedBy;

    @Column(name = "created_at")
    private Instant createdAt;

    public AiQualityRun(Instant executedAt, String mode, String environment, String recordedBy, Instant createdAt) {
        this.executedAt = executedAt;
        this.mode = mode;
        this.environment = environment;
        this.recordedBy = recordedBy;
        this.createdAt = createdAt;
    }
}
