package com.lighthouse.compliance.ifcam.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record DirectoryRow(Map<String, String> values) {

    public DirectoryRow {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public String get(String column) {
        return values.getOrDefault(column, "");
    }

    public String externalId() {
        return get(DirectoryColumns.EXTERNAL_ID);
    }

    public DirectoryRow with(String column, String value) {
        Map<String, String> copy = new LinkedHashMap<>(values);
        copy.put(column, value);
        return new DirectoryRow(copy);
    }

    public DirectoryRow withIfPresent(String column, String value) {
        return value.isEmpty() ? this : with(column, value);
    }
}
