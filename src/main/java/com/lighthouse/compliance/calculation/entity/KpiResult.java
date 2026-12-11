package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "kpi_result")
public class KpiResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    private String kpi;

    @Column(name = "scope_type")
    @Enumerated(EnumType.STRING)
    private ScopeType scopeType;

    @Column(name = "scope_key")
    private String scopeKey;

    @Column(precision = 24, scale = 10)
    private BigDecimal value;

    private String detail;

    public KpiResult(UUID runId, String kpi, ScopeType scopeType, String scopeKey, BigDecimal value, String detail) {
        this.runId = runId;
        this.kpi = kpi;
        this.scopeType = scopeType;
        this.scopeKey = scopeKey;
        this.value = value;
        this.detail = detail;
    }
}
