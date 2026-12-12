package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.entity.ActivityIdentity;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityIdentityRepository extends JpaRepository<ActivityIdentity, UUID> {

    @Query("""
            select s.fileId as fileId, count(s) as total
            from ActivitySourceRow s
            join ActivityIdentity i on i.activityId = s.activityId
            where i.runId = :runId and i.status in :statuses and s.fileId in :fileIds
            group by s.fileId
            """)
    List<FileCount> countByFile(@Param("runId") UUID runId, @Param("statuses") Collection<ResolutionStatus> statuses,
            @Param("fileIds") Collection<UUID> fileIds);

    @Query(value = """
            select s.fileId as fileId, f.originalName as fileName, s.rowNumber as rowNumber, i.status as status,
                   a.provider as provider, a.sourceEmail as sourceEmail, a.contentId as contentId,
                   a.contentName as contentName, a.activityDate as activityDate, a.observedHours as observedHours,
                   a.completed as completed
            from ActivitySourceRow s
            join ActivityIdentity i on i.activityId = s.activityId
            join LearningActivity a on a.id = s.activityId
            join ImportFile f on f.id = s.fileId
            where i.runId = :runId and i.status in :statuses and s.fileId in :fileIds
            order by f.position, s.rowNumber, s.id
            """, countQuery = """
            select count(s)
            from ActivitySourceRow s
            join ActivityIdentity i on i.activityId = s.activityId
            where i.runId = :runId and i.status in :statuses and s.fileId in :fileIds
            """)
    Page<UnmatchedSourceRow> findUnmatchedRows(@Param("runId") UUID runId,
            @Param("statuses") Collection<ResolutionStatus> statuses, @Param("fileIds") Collection<UUID> fileIds,
            Pageable pageable);

    @Query(value = "select a from ActivityIdentity i join LearningActivity a on a.id = i.activityId"
            + " join PersonResult p on p.runId = i.runId and p.personId = i.personId where " + PersonScope.FILTER
            + " and i.status = :status and a.activityDate >= :from and a.activityDate <= :to order by a.activityDate, a.id",
            countQuery = "select count(a) from ActivityIdentity i join LearningActivity a on a.id = i.activityId"
                    + " join PersonResult p on p.runId = i.runId and p.personId = i.personId where " + PersonScope.FILTER
                    + " and i.status = :status and a.activityDate >= :from and a.activityDate <= :to")
    Page<LearningActivity> findActivitiesInScope(@Param("runId") UUID runId, @Param("bu") String bu,
            @Param("category") String category, @Param("personId") UUID personId, @Param("status") ResolutionStatus status,
            @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable pageable);

    @Query("""
            select a.provider as provider,
                   count(a) as records,
                   max(coalesce(a.lastActivityOn, a.activityDate)) as lastActivityOn,
                   sum(a.observedHours) as hours
            from ActivityIdentity i
            join LearningActivity a on a.id = i.activityId
            where i.runId = :runId and i.personId = :personId and i.status = :status
            group by a.provider
            order by a.provider
            """)
    List<PlatformActivityTotals> summarizeByProvider(@Param("runId") UUID runId, @Param("personId") UUID personId,
            @Param("status") ResolutionStatus status);
}
