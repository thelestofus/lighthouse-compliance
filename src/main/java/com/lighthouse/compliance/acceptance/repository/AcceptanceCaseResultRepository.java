package com.lighthouse.compliance.acceptance.repository;

import com.lighthouse.compliance.acceptance.entity.AcceptanceCaseKey;
import com.lighthouse.compliance.acceptance.entity.AcceptanceCaseResult;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AcceptanceCaseResultRepository extends JpaRepository<AcceptanceCaseResult, AcceptanceCaseKey> {

    @Query("select c from AcceptanceCaseResult c where c.id.runId = :runId")
    List<AcceptanceCaseResult> findByRunId(@Param("runId") UUID runId);
}
