package com.lighthouse.compliance.imports.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class XlsxSheetCollector {

    private static final int HEADER_ROW_NUMBER = 1;
    private static final String CELL_ERROR = "CELL_ERROR_VALUE";

    private final String sheetName;
    private final List<CsvRow> rows = new ArrayList<>();
    private final List<RowDiagnostic> diagnostics = new ArrayList<>();
    private final Map<String, Integer> header = new LinkedHashMap<>();
    private DatasetType type;
    private boolean started;

    XlsxSheetCollector(String sheetName) {
        this.sheetName = sheetName;
    }

    boolean accept(XlsxRow row) {
        if (!started) {
            started = true;
            return acceptHeader(row);
        }
        if (!type.storesRows()) {
            return false;
        }
        addRow(row);
        return true;
    }

    Optional<ParsedFile> result() {
        return Optional.ofNullable(type)
                .map(detected -> new ParsedFile(detected, List.copyOf(header.keySet()), rows, diagnostics));
    }

    static String normalizeHeader(String name) {
        return name.replaceAll("[\\s\\u00A0]+", " ").strip();
    }

    private boolean acceptHeader(XlsxRow row) {
        if (row.number() != HEADER_ROW_NUMBER) {
            return false;
        }
        row.cells().forEach((index, name) -> {
            String normalized = normalizeHeader(name);
            if (!normalized.isEmpty()) {
                header.putIfAbsent(normalized, index);
            }
        });
        type = DatasetType.detect(sheetName, header.keySet()).orElse(null);
        if (type != null) {
            TabularFileReader.requireColumns(type, header.keySet());
        }
        return type != null;
    }

    private void addRow(XlsxRow row) {
        Map<String, String> values = new HashMap<>();
        header.forEach((name, index) -> values.put(name, row.cells().get(index)));
        if (values.values().stream().anyMatch(value -> value != null && !value.isBlank())) {
            rows.add(new CsvRow(row.number(), values));
        }
        row.errorColumns().forEach(index -> diagnostics.add(RowDiagnostic.ofRow(
                row.number(), Severity.WARNING, CELL_ERROR, columnName(index),
                "The cell holds a spreadsheet error value and was read as empty.")));
    }

    private String columnName(int index) {
        return header.entrySet().stream()
                .filter(entry -> entry.getValue() == index)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }
}
