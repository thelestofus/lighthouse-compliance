package com.lighthouse.compliance.ifcam.domain;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

public final class CsvFile {

    private static final String BOM = "\uFEFF";
    private static final String LINE_END = "\r\n";

    private CsvFile() {
    }

    public static byte[] bytes(char delimiter, List<String> header, List<List<String>> rows) {
        StringBuilder text = new StringBuilder(BOM);
        text.append(line(delimiter, header));
        rows.forEach(row -> text.append(line(delimiter, row)));
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String line(char delimiter, List<String> values) {
        return values.stream().map(value -> field(delimiter, value)).collect(Collectors.joining(String.valueOf(delimiter))) + LINE_END;
    }

    private static String field(char delimiter, String value) {
        boolean quoted = value.indexOf(delimiter) >= 0 || value.indexOf('"') >= 0 || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0;
        return quoted ? '"' + value.replace("\"", "\"\"") + '"' : value;
    }
}
