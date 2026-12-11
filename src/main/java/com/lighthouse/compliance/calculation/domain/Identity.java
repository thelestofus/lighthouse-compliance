package com.lighthouse.compliance.calculation.domain;

import java.util.Optional;

public record Identity(ResolutionStatus status, Optional<String> personKey) {

    public static final Identity UNRESOLVED = new Identity(ResolutionStatus.UNRESOLVED, Optional.empty());
    public static final Identity CONFLICT = new Identity(ResolutionStatus.CONFLICT, Optional.empty());

    public static Identity resolved(String personKey) {
        return new Identity(ResolutionStatus.RESOLVED, Optional.of(personKey));
    }
}
