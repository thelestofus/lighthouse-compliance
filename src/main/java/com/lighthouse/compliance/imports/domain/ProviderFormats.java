package com.lighthouse.compliance.imports.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class ProviderFormats {

    private static final Map<ActivityProvider, List<String>> REQUIRED = Map.of(
            ActivityProvider.IFCAM, List.of(
                    IfcamColumns.EXTERNAL_ID, IfcamColumns.EMAIL, IfcamColumns.CODE, IfcamColumns.GROUPING_CODE,
                    IfcamColumns.TITLE, IfcamColumns.SESSION, IfcamColumns.REGISTRATION_START,
                    IfcamColumns.REGISTRATION_END, IfcamColumns.SUCCESS, IfcamColumns.FIRST_COMPLETION_DATE_TIME,
                    IfcamColumns.PROGRESS, IfcamColumns.FIRST_COMPLETION_DATE, IfcamColumns.MINUTES_SPENT,
                    IfcamColumns.ESTIMATED_MINUTES, IfcamColumns.LAST_ACCESS),
            ActivityProvider.LINKEDIN_LEARNING, List.of(
                    LinkedInColumns.EMAIL, LinkedInColumns.USER_ID, LinkedInColumns.CONTENT_NAME,
                    LinkedInColumns.CONTENT_TYPE, LinkedInColumns.CONTENT_ID, LinkedInColumns.HOURS_VIEWED,
                    LinkedInColumns.PERCENT_COMPLETED, LinkedInColumns.STARTED, LinkedInColumns.LAST_VIEWED,
                    LinkedInColumns.COMPLETED_AT),
            ActivityProvider.PLURALSIGHT, List.of(
                    PluralsightColumns.EMAIL, PluralsightColumns.CONTENT_ID, PluralsightColumns.CONTENT_NAME,
                    PluralsightColumns.CONTENT_TYPE, PluralsightColumns.CONTENT_DURATION, PluralsightColumns.START_DATE,
                    PluralsightColumns.LAST_VIEW_DATE, PluralsightColumns.YEAR, PluralsightColumns.MONTH,
                    PluralsightColumns.TOTAL_HOURS, PluralsightColumns.COMPLETION),
            ActivityProvider.SUPPLEMENTARY, List.of(
                    SupplementaryColumns.ACTIVITY_ID, SupplementaryColumns.EMAIL, SupplementaryColumns.CONTENT_ID,
                    SupplementaryColumns.COURSE_ID, SupplementaryColumns.PROGRESS, SupplementaryColumns.COMPLETION_DATE,
                    SupplementaryColumns.ACTIVITY_DATE, SupplementaryColumns.HOURS, SupplementaryColumns.REQUEST_ID));

    private ProviderFormats() {
    }

    public static List<String> missingColumns(ActivityProvider provider, Collection<String> header) {
        return REQUIRED.get(provider).stream().filter(column -> !header.contains(column)).toList();
    }

    public static final class IfcamColumns {
        public static final String EXTERNAL_ID = "ExternalId";
        public static final String EMAIL = "Email address";
        public static final String CODE = "Code";
        public static final String GROUPING_CODE = "Grouping code";
        public static final String TITLE = "Formation";
        public static final String SESSION = "Session";
        public static final String REGISTRATION_START = "Start of registration";
        public static final String REGISTRATION_END = "End of registration";
        public static final String SUCCESS = "Success";
        public static final String FIRST_COMPLETION_DATE_TIME = "Date de la première complétude";
        public static final String PROGRESS = "Progression %";
        public static final String FIRST_COMPLETION_DATE = "1ère complétude";
        public static final String MINUTES_SPENT = "Temps passé (min)";
        public static final String ESTIMATED_MINUTES = "Durée estimée (en minutes)";
        public static final String LAST_ACCESS = "Dernier accès";

        private IfcamColumns() {
        }
    }

    public static final class LinkedInColumns {
        public static final String EMAIL = "Email";
        public static final String USER_ID = "Unique User ID";
        public static final String CONTENT_NAME = "Content Name";
        public static final String CONTENT_TYPE = "Content Type";
        public static final String CONTENT_ID = "Content ID";
        public static final String HOURS_VIEWED = "Hours Viewed (LinkedIn Learning and Organization Content Only)";
        public static final String PERCENT_COMPLETED = "Percent Completed";
        public static final String STARTED = "Started (PST/PDT)";
        public static final String LAST_VIEWED = "Last Viewed During Time Range (PST/PDT)";
        public static final String COMPLETED_AT = "Completed At (PST/PDT)";

        private LinkedInColumns() {
        }
    }

    public static final class PluralsightColumns {
        public static final String EMAIL = "Email";
        public static final String CONTENT_ID = "ContentId";
        public static final String CONTENT_NAME = "ContentName";
        public static final String CONTENT_TYPE = "ContentType";
        public static final String CONTENT_DURATION = "ContentDuration";
        public static final String START_DATE = "StartDate";
        public static final String LAST_VIEW_DATE = "LastViewDate";
        public static final String YEAR = "Year";
        public static final String MONTH = "Month";
        public static final String TOTAL_HOURS = "TotalHours";
        public static final String COMPLETION = "CompletionPercentage";

        private PluralsightColumns() {
        }
    }

    public static final class SupplementaryColumns {
        public static final String ACTIVITY_ID = "ActivityID";
        public static final String EMAIL = "EmployeeEmail";
        public static final String CONTENT_ID = "ProviderContentID";
        public static final String COURSE_ID = "CourseID";
        public static final String PROGRESS = "ProgressPercent";
        public static final String COMPLETION_DATE = "CompletionDate";
        public static final String ACTIVITY_DATE = "ActivityDate";
        public static final String HOURS = "Hours";
        public static final String REQUEST_ID = "RequestID";

        private SupplementaryColumns() {
        }
    }
}
