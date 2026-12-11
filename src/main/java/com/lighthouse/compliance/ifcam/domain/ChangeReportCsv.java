package com.lighthouse.compliance.ifcam.domain;

import java.util.List;

public final class ChangeReportCsv {

    private static final char DELIMITER = ',';
    private static final List<String> HEADER = List.of("ExternalId", "Action", "Field", "Before", "After");

    private ChangeReportCsv() {
    }

    public static byte[] write(List<FieldChange> changes) {
        return CsvFile.bytes(DELIMITER, HEADER, changes.stream()
                .map(change -> List.of(change.externalId(), change.action().name(), change.field(), change.before(), change.after()))
                .toList());
    }
}
