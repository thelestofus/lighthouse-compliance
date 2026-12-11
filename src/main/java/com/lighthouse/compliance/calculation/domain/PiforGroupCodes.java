package com.lighthouse.compliance.calculation.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class PiforGroupCodes {

    private static final String GROUP_COLUMN = "Trainings groups target";
    private static final String CODES_COLUMN_PREFIX = "PIFOR";

    private final Map<String, List<String>> codesByGroup;

    private PiforGroupCodes(Map<String, List<String>> codesByGroup) {
        this.codesByGroup = codesByGroup;
    }

    public static PiforGroupCodes of(List<Map<String, String>> rows) {
        return new PiforGroupCodes(rows.stream().collect(Collectors.toMap(
                row -> row.getOrDefault(GROUP_COLUMN, "").strip(), PiforGroupCodes::codesOf, (first, second) -> first)));
    }

    public List<String> codes(String group) {
        return codesByGroup.getOrDefault(group, List.of());
    }

    private static List<String> codesOf(Map<String, String> row) {
        return row.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(CODES_COLUMN_PREFIX))
                .flatMap(entry -> Arrays.stream(entry.getValue().split("\\|")))
                .map(String::strip)
                .filter(code -> !code.isEmpty())
                .distinct()
                .sorted()
                .toList();
    }
}
