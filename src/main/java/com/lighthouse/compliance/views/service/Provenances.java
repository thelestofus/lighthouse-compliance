package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.ActivitySourceRowRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRowRepository;
import com.lighthouse.compliance.imports.repository.SourceRef;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Provenances {

    private final ActivitySourceRowRepository activityRows;
    private final SourceRecordRowRepository recordRows;
    private final SourceRecordRepository records;

    public Map<UUID, List<ActivitySource>> ofActivities(Collection<UUID> activityIds) {
        if (activityIds.isEmpty()) {
            return Map.of();
        }
        return group(activityRows.findSources(activityIds));
    }

    public Map<UUID, ActivitySource> latestOfRecords(Collection<UUID> recordIds) {
        if (recordIds.isEmpty()) {
            return Map.of();
        }
        return group(recordRows.findSources(recordIds)).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getLast()));
    }

    public Optional<String> fileNameOf(DatasetType datasetType) {
        return records.findByDatasetType(datasetType, PageRequest.of(0, 1)).stream().findFirst().map(SourceRecord::getId)
                .map(id -> latestOfRecords(List.of(id)).get(id)).map(ActivitySource::fileName);
    }

    private static Map<UUID, List<ActivitySource>> group(List<SourceRef> sources) {
        return sources.stream().collect(Collectors.groupingBy(SourceRef::getOwnerId,
                Collectors.mapping(Provenances::source, Collectors.toList())));
    }

    private static ActivitySource source(SourceRef source) {
        return new ActivitySource(source.getBatchId(), source.getFileId(), source.getFileName(), source.getRowNumber(),
                source.getOutcome().name());
    }
}
