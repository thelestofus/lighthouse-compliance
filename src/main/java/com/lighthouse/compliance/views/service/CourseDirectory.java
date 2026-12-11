package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CourseDirectory {

    private final SourceRecordRepository records;

    public Map<String, CourseCard> cards(Collection<String> courseIds) {
        if (courseIds.isEmpty()) {
            return Map.of();
        }
        return records.findByDatasetTypeAndNaturalKeyIn(DatasetType.TRAINING_CATALOGUE, courseIds).stream()
                .collect(Collectors.toMap(SourceRecord::getNaturalKey, CourseDirectory::card));
    }

    private static CourseCard card(SourceRecord record) {
        return new CourseCard(record.getNaturalKey(), record.getValues().get("Title"), record.getValues().get("Provider"),
                record.getId(), record.getLastRowNumber());
    }
}
