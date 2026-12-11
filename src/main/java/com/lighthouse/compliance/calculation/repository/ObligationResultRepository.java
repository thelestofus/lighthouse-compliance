package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ObligationResultRepository extends JpaRepository<ObligationResult, UUID> {

    List<ObligationResult> findByRunId(UUID runId);

    List<ObligationResult> findByRunIdAndPersonId(UUID runId, UUID personId);

    List<ObligationResult> findByRunIdAndPersonIdIn(UUID runId, Collection<UUID> personIds);

    @Query("select o.complianceStatus as status, count(o) as total, sum(o.durationHours) as hours"
            + " from ObligationResult o join PersonResult p on p.runId = o.runId and p.personId = o.personId where "
            + PersonScope.FILTER + " group by o.complianceStatus")
    List<ComplianceTotal> totalsByStatus(@Param("runId") UUID runId, @Param("bu") String bu, @Param("category") String category,
            @Param("personId") UUID personId);

    @Query("""
            select p.primaryBu as primaryBu, p.buSupported as buSupported, sum(o.durationHours) as hours
            from ObligationResult o join PersonResult p on p.runId = o.runId and p.personId = o.personId
            where p.runId = :runId and p.active = true and o.complianceStatus = :status
            group by p.primaryBu, p.buSupported
            """)
    List<BucketHours> hoursByBucket(@Param("runId") UUID runId, @Param("status") ComplianceStatus status);

    @Query(value = "select o from ObligationResult o join PersonResult p on p.runId = o.runId and p.personId = o.personId where "
            + PersonScope.FILTER + " and (:courseId is null or o.courseId = :courseId) order by o.deadline, o.id",
            countQuery = "select count(o) from ObligationResult o join PersonResult p on p.runId = o.runId and p.personId = o.personId where "
                    + PersonScope.FILTER + " and (:courseId is null or o.courseId = :courseId)")
    Page<ObligationResult> findInScope(@Param("runId") UUID runId, @Param("bu") String bu, @Param("category") String category,
            @Param("personId") UUID personId, @Param("courseId") String courseId, Pageable pageable);
}
