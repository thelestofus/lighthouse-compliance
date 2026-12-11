package com.lighthouse.compliance.imports.domain;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import org.springframework.boot.json.JsonParseException;
import org.springframework.boot.json.JsonParserFactory;

public final class SourceRecordMapper {

    private static final String AFTER_JSON = "AfterJSON";

    private SourceRecordMapper() {
    }

    public static MappedSourceRow map(DatasetType type, CsvRow row) {
        RowReader reader = new RowReader(row);
        String key = naturalKey(type, reader);
        if (type == DatasetType.HR_MOVEMENTS) {
            requireJsonObject(reader, AFTER_JSON);
        }
        if (reader.rejected()) {
            return new MappedSourceRow(row.rowNumber(), Optional.empty(), reader.diagnostics());
        }
        return new MappedSourceRow(row.rowNumber(), Optional.of(new SourceRecordData(key, presentValues(row))),
                reader.diagnostics());
    }

    private static String naturalKey(DatasetType type, RowReader reader) {
        List<String> parts = type.keyColumns().stream().map(reader::required).map(part -> Objects.toString(part, "")).toList();
        String key = String.join("|", parts);
        return type.lowercasesKey() ? key.toLowerCase(Locale.ROOT) : key;
    }

    private static void requireJsonObject(RowReader reader, String column) {
        if (!isJsonObject(reader.text(column))) {
            reader.error("INVALID_JSON", column, "The value is not a JSON object.");
        }
    }

    private static boolean isJsonObject(String raw) {
        if (raw == null) {
            return false;
        }
        try {
            return JsonParserFactory.getJsonParser().parseMap(raw) != null;
        } catch (JsonParseException exception) {
            return false;
        }
    }

    private static Map<String, String> presentValues(CsvRow row) {
        Map<String, String> values = new TreeMap<>();
        row.values().keySet().forEach(column -> {
            String value = row.value(column);
            if (value != null) {
                values.put(column, value);
            }
        });
        return values;
    }
}
