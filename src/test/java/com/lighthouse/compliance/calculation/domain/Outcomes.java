package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.Optional;

final class Outcomes {

    private Outcomes() {
    }

    static PersonOutcome person(String email, String businessUnit, PersonState state) {
        PersonProfile profile = Hr.profile(Hr.active(email, "Business Unit", businessUnit));
        return new PersonOutcome(profile, Optional.empty(), Optional.empty(), state, 0, 0, 0, 0);
    }

    static EvaluatedObligation obligation(String email, String course, ComplianceStatus status) {
        Obligation obligation = new Obligation(email, course, ObligationKind.PIFOR, LocalDate.of(2026, 12, 20), DeadlineSource.ENTRY_PLUS_DAYS);
        return new EvaluatedObligation(obligation, TrainingStatus.NOT_STARTED, status, Optional.empty(), Optional.empty(), 15,
                Optional.empty(), false);
    }
}
