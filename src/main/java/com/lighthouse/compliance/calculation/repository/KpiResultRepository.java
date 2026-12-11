package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KpiResultRepository extends JpaRepository<KpiResult, UUID> {

    List<KpiResult> findByRunIdAndScopeTypeAndScopeKey(UUID runId, ScopeType scopeType, String scopeKey);

    Optional<KpiResult> findByRunIdAndKpiAndScopeTypeAndScopeKey(UUID runId, String kpi, ScopeType scopeType, String scopeKey);
}
