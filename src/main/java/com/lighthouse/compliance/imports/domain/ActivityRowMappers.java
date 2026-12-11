package com.lighthouse.compliance.imports.domain;

public final class ActivityRowMappers {

    private static final ActivityRowMapper IFCAM = new IfcamActivityMapper();
    private static final ActivityRowMapper LINKEDIN = new LinkedInActivityMapper();
    private static final ActivityRowMapper PLURALSIGHT = new PluralsightActivityMapper();
    private static final ActivityRowMapper SUPPLEMENTARY = new SupplementaryActivityMapper();

    private ActivityRowMappers() {
    }

    public static ActivityRowMapper forProvider(ActivityProvider provider) {
        return switch (provider) {
            case IFCAM -> IFCAM;
            case LINKEDIN_LEARNING -> LINKEDIN;
            case PLURALSIGHT -> PLURALSIGHT;
            case SUPPLEMENTARY -> SUPPLEMENTARY;
        };
    }
}
