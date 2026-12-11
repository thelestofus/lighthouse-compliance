package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.KpiResult;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KpiResultRepository extends JpaRepository<KpiResult, UUID> {
}
