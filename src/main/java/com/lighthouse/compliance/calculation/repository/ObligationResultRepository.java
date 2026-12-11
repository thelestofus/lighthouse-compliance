package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.ObligationResult;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObligationResultRepository extends JpaRepository<ObligationResult, UUID> {
}
