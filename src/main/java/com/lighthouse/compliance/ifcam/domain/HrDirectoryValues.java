package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.HrColumns;
import com.lighthouse.compliance.calculation.domain.PersonProfile;
import com.lighthouse.compliance.calculation.domain.PiforGroupCodes;
import com.lighthouse.compliance.calculation.domain.PiforGroupResolver;
import java.util.Map;

final class HrDirectoryValues {

    private static final String INTERNAL_CODE = "Internal KLx";
    private static final String EXTERNAL_CODE = "External KLx";
    private static final String FULL_NAME = "Full Name";
    private static final String BIRTH_DATE = "Date Of Birth";
    private static final String GENDER = "Gender";

    private final Map<String, String> structureByBusinessUnit;
    private final PiforGroupCodes groupCodes;
    private final PiforGroupResolver groupResolver;
    private final String positionTitleColumn;

    HrDirectoryValues(Map<String, String> structureByBusinessUnit, PiforGroupCodes groupCodes, PiforGroupResolver groupResolver,
            String positionTitleColumn) {
        this.structureByBusinessUnit = structureByBusinessUnit;
        this.groupCodes = groupCodes;
        this.groupResolver = groupResolver;
        this.positionTitleColumn = positionTitleColumn;
    }

    String email(PersonProfile person) {
        return person.field(HrColumns.EMAIL_KLX);
    }

    String firstName(PersonProfile person) {
        return nameParts(person)[0];
    }

    String lastName(PersonProfile person) {
        String[] parts = nameParts(person);
        return parts.length > 1 ? parts[1] : "";
    }

    String code(PersonProfile person) {
        boolean internal = "KLx_Int".equals(person.category());
        String preferred = person.field(internal ? INTERNAL_CODE : EXTERNAL_CODE);
        return preferred.isEmpty() ? person.field(internal ? EXTERNAL_CODE : INTERNAL_CODE) : preferred;
    }

    String positionTitle(PersonProfile person) {
        return person.field(positionTitleColumn);
    }

    String jobStartedOn(PersonProfile person) {
        String internalization = DirectoryDates.format(person.field(HrColumns.INTERNALIZATION_DATE));
        return internalization.isEmpty() ? DirectoryDates.format(person.field(HrColumns.ENTRY_DATE)) : internalization;
    }

    String structure(PersonProfile person) {
        return structureByBusinessUnit.getOrDefault(person.primaryBu(), "");
    }

    String piforCodes(PersonProfile person) {
        return groupResolver.resolve(person).map(group -> PiforTokens.join(groupCodes.codes(group))).orElse("");
    }

    String gender(PersonProfile person) {
        return switch (person.field(GENDER)) {
            case "Male" -> "1";
            case "Female" -> "2";
            default -> "";
        };
    }

    String birthDate(PersonProfile person) {
        return DirectoryDates.format(person.field(BIRTH_DATE));
    }

    String managerEmail(PersonProfile person) {
        return person.field(HrColumns.MANAGER_EMAIL);
    }

    private static String[] nameParts(PersonProfile person) {
        return person.field(FULL_NAME).split("\\s+", 2);
    }
}
