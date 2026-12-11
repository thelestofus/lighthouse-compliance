package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public final class IsoDate {

    private static final int DATE_LENGTH = 10;

    private IsoDate() {
    }

    public static Optional<LocalDate> parse(String value) {
        String text = value == null ? "" : value.strip();
        if (text.length() < DATE_LENGTH) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(text.substring(0, DATE_LENGTH)));
        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }
}
