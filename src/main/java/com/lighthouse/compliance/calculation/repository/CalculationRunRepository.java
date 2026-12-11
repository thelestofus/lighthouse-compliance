package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalculationRunRepository extends JpaRepository<CalculationRun, UUID> {
}
