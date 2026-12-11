package com.lighthouse.compliance.ifcam.domain;

import java.util.List;
import java.util.Map;

public final class DirectoryColumns {

    public static final String EXTERNAL_ID = "ExternalId";
    public static final String LOGIN = "Login";
    public static final String LAST_NAME = "LastName";
    public static final String FIRST_NAME = "FirstName";
    public static final String MAIL = "Mail";
    public static final String DOMAIN = "Import_DomainExternalId";
    public static final String STRUCTURE = "Structures.Structure.ExternalId";
    public static final String PROFILE = "Import_CodeProfils";
    public static final String PREFIX = "Prefix";
    public static final String POSITION_TITLE = "PositionTitle";
    public static final String JOB_STARTED_ON = "JobStartedOn#";
    public static final String CATEGORY = "Category";
    public static final String MANAGER = "ManagerExternalId#";
    public static final String CODE = "Code";
    public static final String PASSWORD = "PasswordClear!";
    public static final String GENDER = "Gender";
    public static final String BORN_ON = "BornOn";
    public static final String DOMAIN_STARTED_ON = "DomainStartedOn#";
    public static final String STARTED_ON = "StartedOn#";
    public static final String FINISHED_ON = "FinishedOn#";
    public static final String LANGUAGE = "Language!";
    public static final String OPTIONAL_FIELD_1 = "OptionalField1";
    public static final String OPTIONAL_FIELD_2 = "OptionalField2";
    public static final String OPTIONAL_FIELD_3 = "OptionalField3";
    public static final String PIFOR_CODES = "OptionalField4#";
    public static final String PRESENCE = "OptionalEnumField4#";
    public static final String OPTIONAL_FIELD_5 = "OptionalField5";
    public static final String IMPORT_NAME = "ImportName";

    public static final String GENERIC_IMPORT_NAME = "Generic";

    public static final List<String> ALL = List.of(EXTERNAL_ID, LOGIN, LAST_NAME, FIRST_NAME, MAIL, DOMAIN, STRUCTURE, PROFILE,
            PREFIX, POSITION_TITLE, JOB_STARTED_ON, CATEGORY, MANAGER, CODE, PASSWORD, GENDER, BORN_ON, DOMAIN_STARTED_ON,
            STARTED_ON, FINISHED_ON, LANGUAGE, OPTIONAL_FIELD_1, OPTIONAL_FIELD_2, OPTIONAL_FIELD_3, PIFOR_CODES, PRESENCE,
            OPTIONAL_FIELD_5, IMPORT_NAME);

    public static final Map<String, String> LEGACY_NAMES = Map.of(
            EXTERNAL_ID, "ExternalID", MAIL, "Email", JOB_STARTED_ON, "JobStartedOn", MANAGER, "ManagerExternalId",
            DOMAIN_STARTED_ON, "DomainStartedOn", STARTED_ON, "StartedOn", FINISHED_ON, "FinishedOn", PRESENCE, "OptionalEnumField42");

    private DirectoryColumns() {
    }
}
