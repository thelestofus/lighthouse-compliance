package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ActivityInput;
import com.lighthouse.compliance.calculation.domain.AssignmentInput;
import com.lighthouse.compliance.calculation.domain.CalculationInputs;
import com.lighthouse.compliance.calculation.domain.CertificationInput;
import com.lighthouse.compliance.calculation.domain.CourseInput;
import com.lighthouse.compliance.calculation.domain.MovementInput;
import com.lighthouse.compliance.calculation.domain.RequestInput;
import com.lighthouse.compliance.calculation.entity.Person;
import com.lighthouse.compliance.calculation.repository.PersonRepository;
import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.LearningActivityRepository;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import com.lighthouse.compliance.projection.entity.AssignmentProjection;
import com.lighthouse.compliance.projection.entity.CertificationProjection;
import com.lighthouse.compliance.projection.entity.CourseProjection;
import com.lighthouse.compliance.projection.entity.RequestProjection;
import com.lighthouse.compliance.projection.repository.AssignmentProjectionRepository;
import com.lighthouse.compliance.projection.repository.CertificationProjectionRepository;
import com.lighthouse.compliance.projection.repository.CourseProjectionRepository;
import com.lighthouse.compliance.projection.repository.RequestProjectionRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CalculationInputLoader {

    private static final String SUPPLEMENTARY_COURSE_COLUMN = "CourseID";

    private final SourceRecordRepository records;
    private final LearningActivityRepository activities;
    private final CourseProjectionRepository courseProjections;
    private final AssignmentProjectionRepository assignmentProjections;
    private final CertificationProjectionRepository certificationProjections;
    private final RequestProjectionRepository requestProjections;
    private final PersonRepository people;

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
                courseProjections.findAll().stream().map(CalculationInputLoader::course).toList(),
                activities.findAll().stream().map(CalculationInputLoader::activity).toList(),
                assignmentProjections.findAll().stream().map(CalculationInputLoader::assignment).toList(),
                certificationProjections.findAll().stream().map(CalculationInputLoader::certification).toList(),
                requests());
    }

    private List<RequestInput> requests() {
        List<RequestProjection> projections = requestProjections.findAll().stream()
                .filter(projection -> projection.getCertificationId() == null).toList();
        Map<UUID, String> keysById = people.findAllById(projections.stream().map(RequestProjection::getPersonId)
                .map(CalculationInputLoader::uuid).flatMap(Optional::stream).distinct().toList()).stream()
                .collect(Collectors.toMap(Person::getId, Person::getEmailKey));
        return projections.stream().map(projection -> new RequestInput(projection.getRequestId(),
                uuid(projection.getPersonId()).map(keysById::get), projection.getRequestDate(), projection.getState())).toList();
    }

    private static Optional<UUID> uuid(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static AssignmentInput assignment(AssignmentProjection projection) {
        return new AssignmentInput(projection.getEmailKey(), projection.getCourseId(), "MANDATORY".equals(projection.getType()),
                projection.getTargetDate());
    }

    private static CourseInput course(CourseProjection projection) {
        return new CourseInput(projection.getCourseId(), projection.getProvider(), projection.getProviderContentId(),
                Optional.ofNullable(projection.getDurationHours()));
    }

    private static CertificationInput certification(CertificationProjection projection) {
        return new CertificationInput(projection.getCertificationId(), projection.getEmailKey(), projection.isRoleRelevant(),
                projection.getValidationState(), projection.getExpirationDate(), projection.getRenewsCertificationId(),
                projection.getValidatedOn());
    }

    public List<MovementInput> movements() {
        return movements(records(DatasetType.HR_MOVEMENTS));
    }

    public List<MovementInput> movements(List<SourceRecord> movementRecords) {
        return movementRecords.stream().map(SourceRecord::getValues).map(CalculationInputLoader::movement).toList();
    }

    public List<Map<String, String>> rows(DatasetType type) {
        return records(type).stream().map(SourceRecord::getValues).toList();
    }

    public List<SourceRecord> records(DatasetType type) {
        return records.findByDatasetTypeAndPresentInLatestTrue(type).stream()
                .sorted(Comparator.comparingInt(SourceRecord::getSourceOrder).thenComparing(SourceRecord::getNaturalKey))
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
                activity.getCompletedOn(), activity.getProgressPercent(), activity.getObservedHours(), activity.getActivityDate(), activity.getRequestId());
    }
}
