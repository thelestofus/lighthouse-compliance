package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.AcceptedSourceRow;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DatasetEventPublisher {

    private static final String EVENT_TYPE = "compliance.dataset.imported";
    private static final int MAX_RECORDS = 500;

    private final ImportFileRepository files;
    private final EventPublisher events;

    void publish(ImportFile file, DatasetType type, List<AcceptedSourceRow> rows) {
        if (!type.learningOwned()) {
            return;
        }
        boolean initialLoad = files.findFirstByDatasetTypeAndStatusOrderByProcessedAtDesc(type, FileStatus.PROCESSED).isEmpty();
        for (int from = 0; from < rows.size(); from += MAX_RECORDS) {
            List<Record> records = rows.subList(from, Math.min(from + MAX_RECORDS, rows.size())).stream()
                    .map(row -> new Record(row.record().naturalKey(), row.rowNumber(), row.record().values())).toList();
            events.publish(EVENT_TYPE, new Payload(file.getBatchId(), file.getId(), file.getOriginalName(), type, initialLoad, records));
        }
    }

    private record Payload(UUID batchId, UUID fileId, String fileName, DatasetType datasetType, boolean initialLoad,
            List<Record> records) {
    }

    private record Record(String naturalKey, int rowNumber, Map<String, String> values) {
    }
}
