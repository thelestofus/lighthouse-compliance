package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class Hr {

    static final LocalDate REFERENCE = LocalDate.of(2026, 12, 10);
    static final Set<String> BUS = Set.of("CACIB", "Corporate Services", "AZQORE");

    private Hr() {
    }

    static Map<String, String> row(String... columnsAndValues) {
        Map<String, String> row = new HashMap<>();
        for (int index = 0; index < columnsAndValues.length; index += 2) {
            row.put(columnsAndValues[index], columnsAndValues[index + 1]);
        }
        return row;
    }

    static Map<String, String> active(String email, String... extra) {
        Map<String, String> row = row("Email K Lx", email, "Is Active", "true", "Employee Type", "Internal",
                "Business Unit", "CACIB", "Entry Date", "2026-01-05", "Role", "Analyst");
        row.putAll(row(extra));
        return row;
    }

    static PersonProfile profile(Map<String, String> row) {
        return PersonProfile.of(EmailAddress.normalize(row.get("Email K Lx")), row, REFERENCE, BUS);
    }

    @SafeVarargs
    static Population population(Map<String, String>... rows) {
        return new PopulationBuilder(REFERENCE, BUS).build(java.util.List.of(rows), java.util.List.of());
    }
}
