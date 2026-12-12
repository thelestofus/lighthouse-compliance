package com.lighthouse.compliance.aiquality.repository;

import com.lighthouse.compliance.aiquality.entity.AiQualityItem;
import com.lighthouse.compliance.aiquality.entity.AiQualityItemKey;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiQualityItemRepository extends JpaRepository<AiQualityItem, AiQualityItemKey> {

    @Query("select i from AiQualityItem i where i.id.runId = :runId order by i.id.position")
    List<AiQualityItem> findByRunIdInOrder(@Param("runId") UUID runId);
}
