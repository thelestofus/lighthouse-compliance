package com.lighthouse.compliance.calculation.domain;

public enum ComplianceStatus {
    COMPLIANT,
    AT_RISK,
    NON_COMPLIANT;

    public boolean isWorseThan(ComplianceStatus previous) {
        return compareTo(previous) > 0;
    }
}
