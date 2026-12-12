package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportFile;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImportFileRepository extends JpaRepository<ImportFile, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from ImportFile f where f.id = :id")
    Optional<ImportFile> lockById(@Param("id") UUID id);

    List<ImportFile> findByBatchIdOrderByPosition(UUID batchId);

    List<ImportFile> findByBatchIdInOrderByPosition(Collection<UUID> batchIds);

    List<ImportFile> findByBatchIdAndStatusOrderByPosition(UUID batchId, FileStatus status);

    Optional<ImportFile> findFirstByDatasetTypeAndStatusOrderByProcessedAtDesc(DatasetType datasetType, FileStatus status);

    List<ImportFile> findByLearningPublishPendingTrueOrderByProcessedAtAscIdAsc();

    boolean existsByDatasetTypeAndStatusAndProcessedAtBefore(DatasetType datasetType, FileStatus status, Instant before);

    boolean existsByIdAndBatchId(UUID id, UUID batchId);
}
