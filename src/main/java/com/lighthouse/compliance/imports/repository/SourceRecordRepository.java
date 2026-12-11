package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceRecordRepository extends JpaRepository<SourceRecord, UUID> {

    List<SourceRecord> findByDatasetTypeAndNaturalKeyIn(DatasetType datasetType, Collection<String> naturalKeys);

    List<SourceRecord> findByDatasetTypeAndPresentInLatestTrue(DatasetType datasetType);

    Page<SourceRecord> findByDatasetType(DatasetType datasetType, Pageable pageable);
}
