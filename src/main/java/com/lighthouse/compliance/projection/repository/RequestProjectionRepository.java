package com.lighthouse.compliance.projection.repository;

import com.lighthouse.compliance.projection.entity.RequestProjection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestProjectionRepository extends JpaRepository<RequestProjection, String> {
}
