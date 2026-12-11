package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportFile;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportFileRepository extends JpaRepository<ImportFile, UUID> {

    List<ImportFile> findByBatchIdOrderByPosition(UUID batchId);

    List<ImportFile> findByBatchIdInOrderByPosition(Collection<UUID> batchIds);

    List<ImportFile> findByBatchIdAndStatusOrderByPosition(UUID batchId, FileStatus status);

    Optional<ImportFile> findFirstByDatasetTypeAndStatusOrderByProcessedAtDesc(DatasetType datasetType, FileStatus status);

    boolean existsByIdAndBatchId(UUID id, UUID batchId);
}
