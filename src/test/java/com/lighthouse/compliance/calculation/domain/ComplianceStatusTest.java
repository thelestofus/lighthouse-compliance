package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ComplianceStatusTest {

    @Test
    void onlyAWorseStatusCountsAsATransitionToNotify() {
        assertThat(ComplianceStatus.AT_RISK.isWorseThan(ComplianceStatus.COMPLIANT)).isTrue();
        assertThat(ComplianceStatus.NON_COMPLIANT.isWorseThan(ComplianceStatus.AT_RISK)).isTrue();
        assertThat(ComplianceStatus.NON_COMPLIANT.isWorseThan(ComplianceStatus.COMPLIANT)).isTrue();
        assertThat(ComplianceStatus.AT_RISK.isWorseThan(ComplianceStatus.NON_COMPLIANT)).isFalse();
        assertThat(ComplianceStatus.COMPLIANT.isWorseThan(ComplianceStatus.AT_RISK)).isFalse();
        assertThat(ComplianceStatus.AT_RISK.isWorseThan(ComplianceStatus.AT_RISK)).isFalse();
    }
}
