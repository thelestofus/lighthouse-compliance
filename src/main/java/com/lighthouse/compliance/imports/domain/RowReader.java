package com.lighthouse.compliance.imports.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class RowReader {

    private final CsvRow row;
    private final List<RowDiagnostic> diagnostics = new ArrayList<>();
    private final Map<String, String> sourceValues = new LinkedHashMap<>();

    private static final BigDecimal HOURS_LIMIT = BigDecimal.TEN.pow(8);
    private static final BigDecimal PERCENT_LIMIT = BigDecimal.TEN.pow(6);

    RowReader(CsvRow row) {
        this.row = row;
        if (row.containsNul()) {
            error("INVALID_CHARACTER", null, "A cell contains a NUL character.");
        }
    }

    int rowNumber() {
        return row.rowNumber();
    }

    String text(String column) {
        String value = row.value(column);
        if (value != null) {
            sourceValues.put(column, value);
        }
        return value;
    }

    String required(String column) {
        String value = text(column);
        if (value == null) {
            error("MISSING_VALUE", column, "The value is required.");
        }
        return value;
    }

    String email(String column) {
        String value = required(column);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    LocalDate date(String column, DateTimeFormatter formatter) {
        String value = text(column);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value, formatter);
        } catch (DateTimeParseException exception) {
            ignored("INVALID_DATE", column, "The date '" + value + "' does not match the expected format.", value);
            return null;
        }
    }

    LocalDate dateOfDateTime(String column, DateTimeFormatter formatter) {
        String value = text(column);
        if (value == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, formatter).toLocalDate();
        } catch (DateTimeParseException exception) {
            ignored("INVALID_DATE", column, "The date '" + value + "' does not match the expected format.", value);
            return null;
        }
    }

    Optional<BigDecimal> decimal(String column) {
        String value = text(column);
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BigDecimal(value));
        } catch (NumberFormatException exception) {
            ignored("INVALID_NUMBER", column, "The value '" + value + "' is not a number.", value);
            return Optional.empty();
        }
    }

    BigDecimal withinHoursColumn(String column, BigDecimal value) {
        return within(column, value, HOURS_LIMIT);
    }

    BigDecimal withinPercentColumn(String column, BigDecimal value) {
        return within(column, value, PERCENT_LIMIT);
    }

    private BigDecimal within(String column, BigDecimal value, BigDecimal limit) {
        if (value != null && value.abs().compareTo(limit) >= 0) {
            error("VALUE_OUT_OF_RANGE", column, "The value is too large to be stored.");
            return null;
        }
        return value;
    }

    void error(String code, String column, String detail) {
        add(Severity.ERROR, code, column, detail, null, DiagnosticOutcomes.ROW_REJECTED);
    }

    void warning(String code, String column, String detail, String outcome) {
        add(Severity.WARNING, code, column, detail, null, outcome);
    }

    void warning(String code, String column, String detail, String rawValue, String outcome) {
        add(Severity.WARNING, code, column, detail, rawValue, outcome);
    }

    void ignored(String code, String column, String detail, String rawValue) {
        add(Severity.WARNING, code, column, detail, rawValue, DiagnosticOutcomes.IGNORED);
    }

    void warning(String code, String column, String detail) {
        add(Severity.WARNING, code, column, detail, null, null);
    }

    void info(String code, String column, String detail, String outcome) {
        add(Severity.INFO, code, column, detail, null, outcome);
    }

    void info(String code, String column, String detail) {
        add(Severity.INFO, code, column, detail, null, null);
    }

    private void add(Severity severity, String code, String column, String detail, String rawValue, String outcome) {
        diagnostics.add(new RowDiagnostic(row.rowNumber(), severity, code, column, detail, rawValue, outcome));
    }

    boolean rejected() {
        return diagnostics.stream().anyMatch(diagnostic -> diagnostic.severity() == Severity.ERROR);
    }

    List<RowDiagnostic> diagnostics() {
        return List.copyOf(diagnostics);
    }

    Map<String, String> sourceValues() {
        return Map.copyOf(sourceValues);
    }

    MappedRow reject() {
        return new MappedRow(row.rowNumber(), Optional.empty(), List.copyOf(diagnostics));
    }

    MappedRow accept(NormalizedActivity activity) {
        return new MappedRow(row.rowNumber(), Optional.of(activity), List.copyOf(diagnostics));
    }
}
