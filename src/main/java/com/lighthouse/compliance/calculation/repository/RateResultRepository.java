package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.RateResult;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateResultRepository extends JpaRepository<RateResult, UUID> {
}
