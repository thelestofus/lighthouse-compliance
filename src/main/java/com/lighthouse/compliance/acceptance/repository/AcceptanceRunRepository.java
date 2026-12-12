package com.lighthouse.compliance.acceptance.repository;

import com.lighthouse.compliance.acceptance.entity.AcceptanceRun;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcceptanceRunRepository extends JpaRepository<AcceptanceRun, UUID> {

    Optional<AcceptanceRun> findFirstByOrderByExecutedAtDescCreatedAtDesc();
}
