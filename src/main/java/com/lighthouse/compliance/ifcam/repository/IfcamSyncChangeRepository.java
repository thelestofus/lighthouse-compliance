package com.lighthouse.compliance.ifcam.repository;

import com.lighthouse.compliance.ifcam.entity.IfcamSyncChange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IfcamSyncChangeRepository extends JpaRepository<IfcamSyncChange, UUID> {

    List<IfcamSyncChange> findBySyncRunIdOrderByChangeOrderAsc(UUID syncRunId, Pageable pageable);
}
