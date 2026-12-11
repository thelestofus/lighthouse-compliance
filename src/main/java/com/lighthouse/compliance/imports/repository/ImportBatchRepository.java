package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.entity.BatchStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface ImportBatchRepository extends JpaRepository<ImportBatch, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("""
            select b from ImportBatch b
            where b.status = com.lighthouse.compliance.imports.entity.BatchStatus.QUEUED
               or (b.status = com.lighthouse.compliance.imports.entity.BatchStatus.RUNNING and b.heartbeatAt < :staleBefore)
            order by b.createdAt
            """)
    List<ImportBatch> lockClaimable(@Param("staleBefore") Instant staleBefore, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from ImportBatch b where b.id = :id")
    Optional<ImportBatch> lockById(@Param("id") UUID id);

    default Optional<ImportBatch> lockOldestClaimable(Instant staleBefore) {
        return lockClaimable(staleBefore, PageRequest.of(0, 1)).stream().findFirst();
    }

    boolean existsByStatusAndHeartbeatAtGreaterThanEqual(BatchStatus status, Instant since);

    long countByStatusIn(Collection<BatchStatus> statuses);

    long countByRequestedBySubjectAndCreatedAtAfter(String subject, Instant since);

    Optional<ImportBatch> findFirstByRequestedBySubjectAndCreatedAtAfterOrderByCreatedAtAsc(String subject, Instant since);
}
