package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.SourceRecordView;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRowRepository;
import com.lighthouse.compliance.imports.repository.SourceRef;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SourceRecordService {

    private static final Sort BY_TYPE_ORDER_AND_KEY = Sort.by("datasetType", "sourceOrder", "naturalKey");

    private final SourceRecordRepository records;
    private final SourceRecordRowRepository recordRows;
    private final ImportViewMapper mapper;

    @Transactional(readOnly = true)
    public ImportViews.Page<SourceRecordView> sourceRecords(Optional<DatasetType> datasetType, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, BY_TYPE_ORDER_AND_KEY);
        Page<SourceRecord> found = datasetType.map(value -> records.findByDatasetType(value, pageable))
                .orElseGet(() -> records.findAll(pageable));
        Map<UUID, List<SourceRef>> sources = recordRows.findSources(found.map(SourceRecord::getId).getContent()).stream()
                .collect(Collectors.groupingBy(SourceRef::getOwnerId));
        List<SourceRecordView> views = found.map(
                record -> mapper.sourceRecordView(record, sources.getOrDefault(record.getId(), List.of()))).getContent();
        log.atDebug()
                .addKeyValue("operation", "source-record.list")
                .addKeyValue("outcome", "success")
                .addKeyValue("count", views.size())
                .log("source-record.read");
        return mapper.page(found, views);
    }
}
