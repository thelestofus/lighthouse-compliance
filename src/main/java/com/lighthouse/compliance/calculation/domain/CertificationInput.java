package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.Set;

public record CertificationInput(String certificationId, String emailKey, boolean roleRelevant, String validationState,
        LocalDate expirationDate, String renewsCertificationId, LocalDate validatedOn) {

    private static final Set<String> HELD_STATES = Set.of("VALIDATED", "EXPIRED");

    public boolean countsAsObligation() {
        return roleRelevant && expirationDate != null && HELD_STATES.contains(validationState.toUpperCase());
    }

    public boolean inForceOn(LocalDate referenceDate) {
        boolean renewal = renewsCertificationId != null && !renewsCertificationId.isBlank();
        return !renewal || validatedOn == null || !validatedOn.isAfter(referenceDate);
    }
}
