package com.lighthouse.compliance.aiquality.repository;

import com.lighthouse.compliance.aiquality.entity.AiQualityRun;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiQualityRunRepository extends JpaRepository<AiQualityRun, UUID> {

    Optional<AiQualityRun> findFirstByOrderByExecutedAtDescCreatedAtDesc();
}
