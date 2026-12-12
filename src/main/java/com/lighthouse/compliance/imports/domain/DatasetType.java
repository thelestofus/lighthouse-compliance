package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.imports.domain.DatasetKind.COMPLEMENTARY;
import static com.lighthouse.compliance.imports.domain.DatasetKind.REFERENCE;
import static com.lighthouse.compliance.imports.domain.ImportMode.ACTIVITY;
import static com.lighthouse.compliance.imports.domain.ImportMode.APPEND;
import static com.lighthouse.compliance.imports.domain.ImportMode.SNAPSHOT;
import static com.lighthouse.compliance.imports.domain.ImportMode.SPEC;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public enum DatasetType {
    IFCAM_ACTIVITY(REFERENCE, null, List.of("ExternalId", "Date de la première complétude"), List.of(), ACTIVITY),
    LINKEDIN_ACTIVITY(REFERENCE, null, List.of("Unique User ID", "Content ID"), List.of(), ACTIVITY),
    PLURALSIGHT_ACTIVITY(REFERENCE, null, List.of("AccountName", "CompletionPercentage"), List.of(), ACTIVITY),
    HR_EMPLOYEES(REFERENCE, "Sheet1", List.of("Email K Lx", "Is Active", "Employee Type"), List.of("Email K Lx"), SNAPSHOT),
    STRUCTURE_REFERENCE(REFERENCE, "Sheet1", List.of("BU KLx 360", "Structure Name"), List.of("BU KLx 360"), SNAPSHOT),
    PIFOR_TARGET_GROUPS(REFERENCE, "IFCAM_PIFOR_List", List.of("Trainings groups target", "KLx Int or Ext"),
            List.of("Trainings groups target"), SNAPSHOT),
    IFCAM_DIRECTORY_SPEC(REFERENCE, "Utilisateurs", List.of("ImportName", "OptionalField5"), List.of(), SPEC),
    IFCAM_PREVIOUS_DIRECTORY(REFERENCE, null, List.of("ExternalID", "Import_DomainExternalId"), List.of("ExternalID"), SNAPSHOT),
    HR_CONTRACT_HISTORY(COMPLEMENTARY, null, List.of("PersonReference", "SourceRow"), List.of("PersonReference", "SourceRow"),
            APPEND),
    HR_MOVEMENTS(COMPLEMENTARY, null, List.of("MovementID", "AfterJSON"), List.of("MovementID"), APPEND),
    PIFOR_COURSE_MAPPING(COMPLEMENTARY, null, List.of("PIFORCode", "InitialDeadlineDays"), List.of("PIFORCode"), SNAPSHOT),
    TRAINING_CATALOGUE(COMPLEMENTARY, null, List.of("CourseID", "ProviderContentID", "DurationHours"), List.of("CourseID"),
            SNAPSHOT),
    SUPPLEMENTARY_ACTIVITY(COMPLEMENTARY, null, List.of("ActivityID", "ProviderContentID", "RequestID"), List.of(), ACTIVITY),
    TRAINING_REQUESTS(COMPLEMENTARY, null, List.of("RequestID", "Justification"), List.of("RequestID"), APPEND),
    TRAINING_APPROVALS(COMPLEMENTARY, null, List.of("ApprovalID", "Decision"), List.of("ApprovalID"), APPEND),
    TRAINING_ASSIGNMENTS(COMPLEMENTARY, null, List.of("AssignmentID", "Type", "TargetDate"), List.of("AssignmentID"), APPEND),
    CERTIFICATIONS(COMPLEMENTARY, null, List.of("CertificationID", "ValidationState"), List.of("CertificationID"), APPEND),
    LEARNING_PATHS(COMPLEMENTARY, null, List.of("PathID", "ModuleID"), List.of("PathID", "ModuleID"), SNAPSHOT),
    LEARNING_PATH_ASSIGNMENTS(COMPLEMENTARY, null, List.of("PathAssignmentID"), List.of("PathAssignmentID"), APPEND),
    PLATFORM_ACCESS(COMPLEMENTARY, null, List.of("AccessID", "RenewalDate"), List.of("AccessID"), APPEND);

    private static final String PERSON_REFERENCE = "PersonReference";

    private final DatasetKind kind;
    private final String sheet;
    private final List<String> signature;
    private final List<String> keyColumns;
    private final ImportMode mode;

    DatasetType(DatasetKind kind, String sheet, List<String> signature, List<String> keyColumns, ImportMode mode) {
        this.kind = kind;
        this.sheet = sheet;
        this.signature = signature;
        this.keyColumns = keyColumns;
        this.mode = mode;
    }

    public static Optional<DatasetType> detect(String sheet, Collection<String> header) {
        return Arrays.stream(values())
                .filter(type -> sameSheet(type.sheet, sheet) && type.matches(header))
                .findFirst();
    }

    public DatasetKind kind() {
        return kind;
    }

    public ImportMode mode() {
        return mode;
    }

    public List<String> keyColumns() {
        return keyColumns;
    }

    public boolean learningOwned() {
        return switch (this) {
            case TRAINING_CATALOGUE, TRAINING_REQUESTS, TRAINING_APPROVALS, TRAINING_ASSIGNMENTS, CERTIFICATIONS, LEARNING_PATHS,
                    LEARNING_PATH_ASSIGNMENTS, PLATFORM_ACCESS -> true;
            default -> false;
        };
    }

    public int learningPublishRank() {
        return switch (this) {
            case TRAINING_CATALOGUE -> 0;
            case LEARNING_PATHS -> 1;
            case TRAINING_REQUESTS -> 2;
            case TRAINING_APPROVALS -> 3;
            case TRAINING_ASSIGNMENTS -> 4;
            case LEARNING_PATH_ASSIGNMENTS -> 5;
            case CERTIFICATIONS -> 6;
            case PLATFORM_ACCESS -> 7;
            default -> throw new IllegalStateException(name() + " is not published to Learning");
        };
    }

    public boolean lowercasesKey() {
        return this == HR_EMPLOYEES;
    }

    public ActivityProvider activityProvider() {
        return switch (this) {
            case IFCAM_ACTIVITY -> ActivityProvider.IFCAM;
            case LINKEDIN_ACTIVITY -> ActivityProvider.LINKEDIN_LEARNING;
            case PLURALSIGHT_ACTIVITY -> ActivityProvider.PLURALSIGHT;
            case SUPPLEMENTARY_ACTIVITY -> ActivityProvider.SUPPLEMENTARY;
            default -> throw new IllegalStateException(name() + " is not an activity dataset");
        };
    }

    public List<String> missingColumns(Collection<String> header) {
        return mode == ACTIVITY ? ProviderFormats.missingColumns(activityProvider(), header) : List.of();
    }

    public boolean storesRows() {
        return mode != SPEC;
    }

    private static boolean sameSheet(String expected, String actual) {
        return expected == null || actual == null
                ? expected == actual
                : expected.replace('_', ' ').equalsIgnoreCase(actual.replace('_', ' ').strip());
    }

    private boolean matches(Collection<String> header) {
        return header.containsAll(signature) && !(this == HR_EMPLOYEES && header.contains(PERSON_REFERENCE));
    }
}
