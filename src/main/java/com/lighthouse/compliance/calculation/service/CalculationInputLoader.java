package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ActivityInput;
import com.lighthouse.compliance.calculation.domain.CalculationInputs;
import com.lighthouse.compliance.calculation.domain.MovementInput;
import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.LearningActivityRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CalculationInputLoader {

    private static final String SUPPLEMENTARY_COURSE_COLUMN = "CourseID";

    private final SourceRecordRepository records;
    private final LearningActivityRepository activities;

    public CalculationInputs load() {
        return new CalculationInputs(
                rows(DatasetType.HR_EMPLOYEES),
                movements(),
                rows(DatasetType.HR_CONTRACT_HISTORY),
                rows(DatasetType.STRUCTURE_REFERENCE).stream().map(row -> row.getOrDefault("BU KLx 360", "").strip())
                        .filter(unit -> !unit.isEmpty()).collect(Collectors.toSet()),
                rows(DatasetType.PIFOR_TARGET_GROUPS),
                rows(DatasetType.TRAINING_CATALOGUE),
                rows(DatasetType.PIFOR_COURSE_MAPPING),
                activities.findAll().stream().map(CalculationInputLoader::activity).toList());
    }

    public List<MovementInput> movements() {
        return rows(DatasetType.HR_MOVEMENTS).stream().map(CalculationInputLoader::movement).toList();
    }

    public List<Map<String, String>> rows(DatasetType type) {
        return records.findByDatasetTypeAndPresentInLatestTrue(type).stream()
                .sorted(Comparator.comparingInt(SourceRecord::getSourceOrder).thenComparing(SourceRecord::getNaturalKey))
                .map(SourceRecord::getValues)
                .toList();
    }

    private static MovementInput movement(Map<String, String> row) {
        return new MovementInput(row.getOrDefault("MovementID", ""), row.getOrDefault("EffectiveDate", ""),
                row.getOrDefault("EmployeeEmailBefore", ""), row.getOrDefault("AfterJSON", "{}"));
    }

    private static ActivityInput activity(LearningActivity activity) {
        String courseId = activity.getProvider() == ActivityProvider.SUPPLEMENTARY
                ? activity.getSourceValues().get(SUPPLEMENTARY_COURSE_COLUMN) : null;
        return new ActivityInput(activity.getId(), activity.getProvider(), activity.getSourceEmail(), activity.getContentId(),
                activity.getGroupingCode(), courseId, activity.getRegistrationEnd(), activity.isCompleted(),
                activity.getCompletedOn(), activity.getProgressPercent(), activity.getObservedHours(), activity.getActivityDate());
    }
}
