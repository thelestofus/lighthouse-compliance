package com.lighthouse.compliance.ifcam.repository;

import com.lighthouse.compliance.ifcam.entity.IfcamSyncException;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IfcamSyncExceptionRepository extends JpaRepository<IfcamSyncException, UUID> {

    List<IfcamSyncException> findBySyncRunIdOrderByExternalIdAscCodeAsc(UUID syncRunId);
}
