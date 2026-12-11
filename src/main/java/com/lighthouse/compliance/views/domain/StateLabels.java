package com.lighthouse.compliance.views.domain;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.TrainingStatus;
import java.util.Locale;

public final class StateLabels {

    private StateLabels() {
    }

    public static String of(PersonState state) {
        return switch (state) {
            case NON_COMPLIANT -> "Non-Compliant";
            case UNRESOLVED -> "Unresolved";
            case AT_RISK -> "At Risk";
            case COMPLIANT -> "Compliant";
            case NOT_APPLICABLE -> "Not Applicable";
        };
    }

    public static String of(ComplianceStatus status) {
        return switch (status) {
            case NON_COMPLIANT -> "Non-Compliant";
            case AT_RISK -> "At Risk";
            case COMPLIANT -> "Compliant";
        };
    }

    public static String of(TrainingStatus status) {
        return switch (status) {
            case COMPLETED -> "Completed";
            case NOT_COMPLETED -> "Not Completed";
            case IN_PROGRESS -> "In Progress";
            case NOT_STARTED -> "Not Started";
        };
    }

    public static String role(String roleName) {
        return roleName.charAt(0) + roleName.substring(1).toLowerCase(Locale.ROOT);
    }
}
