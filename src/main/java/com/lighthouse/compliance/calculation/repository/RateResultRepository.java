package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.RateResult;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateResultRepository extends JpaRepository<RateResult, UUID> {

    Optional<RateResult> findByRunIdAndRateAndScopeTypeAndScopeKey(UUID runId, RateType rate, ScopeType scopeType, String scopeKey);

    List<RateResult> findByRunIdAndRate(UUID runId, RateType rate);
}
