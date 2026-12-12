package com.lighthouse.compliance.projection.repository;

import com.lighthouse.compliance.projection.entity.AssignmentProjection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentProjectionRepository extends JpaRepository<AssignmentProjection, String> {
}
