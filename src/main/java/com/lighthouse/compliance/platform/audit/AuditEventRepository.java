package com.lighthouse.compliance.platform.audit;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    @Query(value = "select a from AuditEvent a where a.occurredAt >= :from and a.occurredAt < :to"
            + " order by a.occurredAt desc, a.id desc",
            countQuery = "select count(a) from AuditEvent a where a.occurredAt >= :from and a.occurredAt < :to")
    Page<AuditEvent> findBetween(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);
}
