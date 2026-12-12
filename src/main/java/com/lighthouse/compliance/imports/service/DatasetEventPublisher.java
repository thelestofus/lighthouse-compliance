package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.FileRecord;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRowRepository;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DatasetEventPublisher {

    private static final String EVENT_TYPE = "compliance.dataset.imported";
    private static final int MAX_RECORDS = 500;

    private final ImportFileRepository files;
    private final SourceRecordRowRepository rows;
    private final EventPublisher events;

    @Transactional
    public void publishPending() {
        files.findByLearningPublishPendingTrueOrderByProcessedAtAscIdAsc().stream()
                .sorted(Comparator.comparingInt(file -> file.getDatasetType().learningPublishRank()))
                .forEach(this::publish);
    }

    private void publish(ImportFile file) {
        boolean initialLoad = !files.existsByDatasetTypeAndStatusAndProcessedAtBefore(
                file.getDatasetType(), FileStatus.PROCESSED, file.getProcessedAt());
        List<Record> records = rows.findFileRecords(file.getId()).stream().map(DatasetEventPublisher::record).toList();
        for (int from = 0; from < records.size(); from += MAX_RECORDS) {
            List<Record> chunk = records.subList(from, Math.min(from + MAX_RECORDS, records.size()));
            events.publish(EVENT_TYPE, new Payload(file.getBatchId(), file.getId(), file.getOriginalName(), file.getDatasetType().name(),
                    initialLoad, chunk));
        }
        file.completeLearningPublish();
    }

    private static Record record(FileRecord row) {
        return new Record(row.getNaturalKey(), row.getRowNumber(), row.getValues());
    }

    private record Payload(UUID batchId, UUID fileId, String fileName, String datasetType, boolean initialLoad,
            List<Record> records) {
    }

    private record Record(String naturalKey, int rowNumber, Map<String, String> values) {
    }
}
