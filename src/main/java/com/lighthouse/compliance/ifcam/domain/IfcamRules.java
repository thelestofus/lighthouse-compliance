package com.lighthouse.compliance.ifcam.domain;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("lighthouse.ifcam")
public record IfcamRules(
        String fallbackManagerId,
        String newIdPrefix,
        String domainExternalId,
        String newProfile,
        String defaultLanguage,
        String positionTitleColumn,
        EmptyManagerPolicy emptyManagerPolicy) {

    public static IfcamRules defaults() {
        return new IfcamRules("I9000035", "NEW-", "462", "Apprenant", "2", "Job Title", EmptyManagerPolicy.KEEP_PREVIOUS);
    }
}
