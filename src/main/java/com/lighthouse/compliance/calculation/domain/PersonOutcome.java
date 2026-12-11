package com.lighthouse.compliance.calculation.domain;

import java.util.Optional;

public record PersonOutcome(PersonProfile profile, Optional<String> managerKey, Optional<String> piforGroup, PersonState state,
        int obligations, int nonCompliant, int atRisk, int compliant) {
}
