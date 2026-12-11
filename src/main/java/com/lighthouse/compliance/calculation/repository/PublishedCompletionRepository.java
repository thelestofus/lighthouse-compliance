package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.PublishedCompletion;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PublishedCompletionRepository extends JpaRepository<PublishedCompletion, UUID> {
}
