package com.lighthouse.compliance.projection.repository;

import com.lighthouse.compliance.projection.entity.CourseProjection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseProjectionRepository extends JpaRepository<CourseProjection, String> {
}
