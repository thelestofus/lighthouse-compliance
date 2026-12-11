package com.lighthouse.compliance.ifcam.repository;

import com.lighthouse.compliance.ifcam.entity.IfcamSyncRun;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IfcamSyncRunRepository extends JpaRepository<IfcamSyncRun, UUID> {
}
