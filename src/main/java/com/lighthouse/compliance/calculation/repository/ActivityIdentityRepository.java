package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.entity.ActivityIdentity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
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
}
