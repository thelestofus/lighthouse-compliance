package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.CalculationDiagnostic;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalculationDiagnosticRepository extends JpaRepository<CalculationDiagnostic, UUID> {
}
