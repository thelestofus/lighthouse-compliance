package com.lighthouse.compliance.imports.domain;

import java.util.Map;

public record CsvRow(int rowNumber, Map<String, String> values) {

    public boolean containsNul() {
        return values.values().stream().anyMatch(value -> value != null && value.indexOf('\0') >= 0);
    }

    public String value(String column) {
        String raw = values.get(column);
        if (raw == null) {
            return null;
        }
        String trimmed = raw.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
