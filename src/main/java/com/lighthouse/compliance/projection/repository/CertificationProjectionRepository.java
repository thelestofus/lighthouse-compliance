package com.lighthouse.compliance.projection.repository;

import com.lighthouse.compliance.projection.entity.CertificationProjection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificationProjectionRepository extends JpaRepository<CertificationProjection, String> {
}
