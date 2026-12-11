package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "rate_result")
public class RateResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    @Column(name = "rate")
    @Enumerated(EnumType.STRING)
    private RateType rate;

    @Column(name = "scope_type")
    @Enumerated(EnumType.STRING)
    private ScopeType scopeType;

    @Column(name = "scope_key")
    private String scopeKey;

    private long numerator;

    private long denominator;

    public RateResult(UUID runId, RateType rate, ScopeType scopeType, String scopeKey, long numerator, long denominator) {
        this.runId = runId;
        this.rate = rate;
        this.scopeType = scopeType;
        this.scopeKey = scopeKey;
        this.numerator = numerator;
        this.denominator = denominator;
    }
}
