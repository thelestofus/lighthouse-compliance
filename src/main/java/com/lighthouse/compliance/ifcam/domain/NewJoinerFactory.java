package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.PersonProfile;
import java.util.LinkedHashMap;
import java.util.Map;

final class NewJoinerFactory {

    private static final String NEW_PRESENCE = "1";

    private final HrDirectoryValues hr;
    private final IfcamRules rules;

    NewJoinerFactory(HrDirectoryValues hr, IfcamRules rules) {
        this.hr = hr;
        this.rules = rules;
    }

    String externalId(PersonProfile person) {
        return rules.newIdPrefix() + hr.code(person);
    }

    DirectoryRow create(PersonProfile person) {
        Map<String, String> values = new LinkedHashMap<>();
        DirectoryColumns.ALL.forEach(column -> values.put(column, ""));
        DirectoryRow row = new DirectoryRow(values);
        return row
                .with(DirectoryColumns.EXTERNAL_ID, externalId(person))
                .with(DirectoryColumns.LOGIN, hr.email(person))
                .with(DirectoryColumns.LAST_NAME, hr.lastName(person))
                .with(DirectoryColumns.FIRST_NAME, hr.firstName(person))
                .with(DirectoryColumns.MAIL, hr.email(person))
                .with(DirectoryColumns.DOMAIN, rules.domainExternalId())
                .with(DirectoryColumns.STRUCTURE, hr.structure(person))
                .with(DirectoryColumns.PROFILE, rules.newProfile())
                .with(DirectoryColumns.PREFIX, hr.gender(person))
                .with(DirectoryColumns.POSITION_TITLE, hr.positionTitle(person))
                .with(DirectoryColumns.JOB_STARTED_ON, hr.jobStartedOn(person))
                .with(DirectoryColumns.CATEGORY, person.category())
                .with(DirectoryColumns.CODE, hr.code(person))
                .with(DirectoryColumns.GENDER, hr.gender(person))
                .with(DirectoryColumns.BORN_ON, hr.birthDate(person))
                .with(DirectoryColumns.LANGUAGE, rules.defaultLanguage())
                .with(DirectoryColumns.PIFOR_CODES, hr.piforCodes(person))
                .with(DirectoryColumns.PRESENCE, NEW_PRESENCE)
                .with(DirectoryColumns.IMPORT_NAME, DirectoryColumns.GENERIC_IMPORT_NAME);
    }
}
