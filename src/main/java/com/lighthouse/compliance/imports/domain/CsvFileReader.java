package com.lighthouse.compliance.imports.domain;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;

final class CsvFileReader {

    private static final int FIRST_DATA_ROW = 2;

    private CsvFileReader() {
    }

    static ParsedFile read(byte[] content) {
        String text = decode(content);
        char delimiter = delimiterOf(firstLine(text));
        try (CSVParser parser = CSVParser.parse(text, format(delimiter))) {
            Map<String, Integer> header = strippedHeader(parser.getHeaderMap());
            DatasetType type = DatasetType.detect(null, header.keySet())
                    .orElseThrow(() -> new FileRejectedException("UNKNOWN_FORMAT",
                            "The header does not match any known dataset."));
            TabularFileReader.requireColumns(type, header.keySet());
            return readRows(parser, header, type);
        } catch (IOException | UncheckedIOException | IllegalStateException | IllegalArgumentException exception) {
            throw new FileRejectedException("UNREADABLE_CSV", "The file is not a readable CSV.");
        }
    }

    private static ParsedFile readRows(CSVParser parser, Map<String, Integer> header, DatasetType type) {
        List<CsvRow> rows = new ArrayList<>();
        List<RowDiagnostic> diagnostics = new ArrayList<>();
        int columnCount = parser.getHeaderNames().size();
        int rowNumber = FIRST_DATA_ROW;
        for (CSVRecord record : parser) {
            if (record.size() != columnCount) {
                diagnostics.add(RowDiagnostic.ofRow(rowNumber, Severity.WARNING, "COLUMN_COUNT_MISMATCH", null,
                        "Expected " + columnCount + " columns and found " + record.size() + "."));
            }
            Map<String, String> values = new HashMap<>();
            header.forEach((name, index) -> values.put(name, index < record.size() ? record.get(index) : null));
            rows.add(new CsvRow(rowNumber, values));
            rowNumber++;
        }
        return new ParsedFile(type, List.copyOf(header.keySet()), rows, diagnostics);
    }

    private static String decode(byte[] content) {
        int offset = hasUtf8Bom(content) ? 3 : 0;
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content, offset, content.length - offset))
                    .toString();
        } catch (CharacterCodingException exception) {
            throw new FileRejectedException("INVALID_ENCODING", "The file is not valid UTF-8.");
        }
    }

    private static boolean hasUtf8Bom(byte[] content) {
        return content.length >= 3 && content[0] == (byte) 0xEF && content[1] == (byte) 0xBB && content[2] == (byte) 0xBF;
    }

    private static String firstLine(String text) {
        int end = text.indexOf('\n');
        String line = end < 0 ? text : text.substring(0, end);
        if (line.isBlank()) {
            throw new FileRejectedException("EMPTY_FILE", "The file has no header.");
        }
        return line;
    }

    private static char delimiterOf(String headerLine) {
        long semicolons = headerLine.chars().filter(character -> character == ';').count();
        long commas = headerLine.chars().filter(character -> character == ',').count();
        return semicolons > commas ? ';' : ',';
    }

    private static CSVFormat format(char delimiter) {
        return CSVFormat.RFC4180.builder()
                .setDelimiter(delimiter)
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setAllowMissingColumnNames(true)
                .setDuplicateHeaderMode(DuplicateHeaderMode.ALLOW_EMPTY)
                .get();
    }

    private static Map<String, Integer> strippedHeader(Map<String, Integer> header) {
        Map<String, Integer> stripped = new LinkedHashMap<>();
        header.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .filter(entry -> entry.getKey() != null && !entry.getKey().isBlank())
                .forEach(entry -> stripped.putIfAbsent(entry.getKey().strip(), entry.getValue()));
        return stripped;
    }
}
