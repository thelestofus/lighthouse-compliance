package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.entity.ActivitySourceRow;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivitySourceRowRepository extends JpaRepository<ActivitySourceRow, UUID> {

    @Query("""
            select s.activityId as ownerId, f.batchId as batchId, f.id as fileId, f.originalName as fileName,
                   s.rowNumber as rowNumber, s.outcome as outcome
            from ActivitySourceRow s
            join ImportFile f on f.id = s.fileId
            join ImportBatch b on b.id = f.batchId
            where s.activityId in :activityIds
            order by b.createdAt, f.position, s.rowNumber
            """)
    List<SourceRef> findSources(@Param("activityIds") Collection<UUID> activityIds);

    @Query("""
            select a.provider as provider, count(s) as sourceRows, max(f.processedAt) as lastImportedAt
            from ActivitySourceRow s
            join LearningActivity a on a.id = s.activityId
            join ImportFile f on f.id = s.fileId
            group by a.provider
            """)
    List<ProviderSourceTotals> summarizeByProvider();
}
