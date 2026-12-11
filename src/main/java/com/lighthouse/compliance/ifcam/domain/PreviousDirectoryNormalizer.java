package com.lighthouse.compliance.ifcam.domain;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PreviousDirectoryNormalizer {

    private static final Set<String> VALID_LANGUAGES = Set.of("1", "2");

    private final String defaultLanguage;
    private final Map<NormalizationKind, Integer> diagnostics = new EnumMap<>(NormalizationKind.class);
    private final Set<String> renamedHeaders = new HashSet<>();

    public PreviousDirectoryNormalizer(String defaultLanguage) {
        this.defaultLanguage = defaultLanguage;
    }

    public NormalizedDirectory normalize(List<Map<String, String>> rawRows) {
        List<DirectoryRow> rows = rawRows.stream().map(this::normalizeRow).toList();
        diagnostics.merge(NormalizationKind.HEADER_RENAMED, renamedHeaders.size(), Integer::sum);
        diagnostics.values().removeIf(count -> count == 0);
        return new NormalizedDirectory(rows, diagnostics);
    }

    private DirectoryRow normalizeRow(Map<String, String> raw) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String column : DirectoryColumns.ALL) {
            values.put(column, read(raw, column));
        }
        DirectoryRow row = new DirectoryRow(values);
        count(NormalizationKind.COLUMNS_ADDED, !raw.containsKey(DirectoryColumns.OPTIONAL_FIELD_5));
        count(NormalizationKind.PASSWORD_CLEARED, !row.get(DirectoryColumns.PASSWORD).isEmpty());
        return row.with(DirectoryColumns.PASSWORD, "")
                .with(DirectoryColumns.OPTIONAL_FIELD_5, "")
                .with(DirectoryColumns.IMPORT_NAME, DirectoryColumns.GENERIC_IMPORT_NAME)
                .with(DirectoryColumns.LANGUAGE, language(row.get(DirectoryColumns.LANGUAGE)))
                .with(DirectoryColumns.PIFOR_CODES, piforCodes(row.get(DirectoryColumns.PIFOR_CODES)));
    }

    private String read(Map<String, String> raw, String column) {
        String legacy = DirectoryColumns.LEGACY_NAMES.get(column);
        String value = raw.get(column);
        if (value == null && legacy != null && raw.containsKey(legacy)) {
            renamedHeaders.add(legacy);
            value = raw.get(legacy);
        }
        return trimmed(value);
    }

    private String trimmed(String value) {
        String text = value == null ? "" : value;
        count(NormalizationKind.TEXT_TRIMMED, !text.equals(text.strip()));
        return text.strip();
    }

    private String language(String value) {
        boolean valid = VALID_LANGUAGES.contains(value);
        count(NormalizationKind.LANGUAGE_DEFAULTED, !valid);
        return valid ? value : defaultLanguage;
    }

    private String piforCodes(String value) {
        String normalized = PiforTokens.normalize(value);
        count(NormalizationKind.PIFOR_TOKENS_NORMALIZED, !normalized.equals(value));
        return normalized;
    }

    private void count(NormalizationKind kind, boolean applies) {
        if (applies) {
            diagnostics.merge(kind, 1, Integer::sum);
        }
    }
}
