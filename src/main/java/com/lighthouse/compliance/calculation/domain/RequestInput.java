package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.Optional;

public record RequestInput(String requestId, Optional<String> personKey, LocalDate requestDate, String state) {

    private static final String APPROVED = "APPROVED";
    private static final String IMPLEMENTED = "IMPLEMENTED";

    public boolean approved() {
        return APPROVED.equals(state) || IMPLEMENTED.equals(state);
    }
}
