package com.lighthouse.compliance.ifcam.repository;

import com.lighthouse.compliance.ifcam.entity.IfcamSyncChange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IfcamSyncChangeRepository extends JpaRepository<IfcamSyncChange, UUID> {

    List<IfcamSyncChange> findBySyncRunIdOrderByChangeOrderAsc(UUID syncRunId, Pageable pageable);

    @Query(value = "select c from IfcamSyncChange c where c.syncRunId = :syncRunId"
            + " and (:externalId is null or c.externalId = :externalId) and (:field is null or c.field = :field)"
            + " order by c.changeOrder",
            countQuery = "select count(c) from IfcamSyncChange c where c.syncRunId = :syncRunId"
                    + " and (:externalId is null or c.externalId = :externalId) and (:field is null or c.field = :field)")
    Page<IfcamSyncChange> findFiltered(@Param("syncRunId") UUID syncRunId, @Param("externalId") String externalId,
            @Param("field") String field, Pageable pageable);
}
