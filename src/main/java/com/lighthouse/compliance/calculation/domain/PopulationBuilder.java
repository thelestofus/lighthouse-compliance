package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.json.JsonParserFactory;

public final class PopulationBuilder {

    private final LocalDate referenceDate;
    private final Set<String> supportedBus;

    public PopulationBuilder(LocalDate referenceDate, Set<String> supportedBus) {
        this.referenceDate = referenceDate;
        this.supportedBus = supportedBus;
    }

    public Population build(List<Map<String, String>> hrRows, List<MovementInput> movements) {
        Map<String, Map<String, String>> fieldsByKey = new LinkedHashMap<>();
        hrRows.forEach(row -> addHrRow(fieldsByKey, row));
        Map<String, String> aliases = new LinkedHashMap<>();
        List<Finding> findings = new ArrayList<>();
        applicable(movements).forEach(movement -> apply(movement, fieldsByKey, aliases, findings));
        Map<String, PersonProfile> people = new LinkedHashMap<>();
        fieldsByKey.forEach((key, fields) -> people.put(key, PersonProfile.of(key, fields, referenceDate, supportedBus)));
        return new Population(people, aliases, findings);
    }

    private static void addHrRow(Map<String, Map<String, String>> fieldsByKey, Map<String, String> row) {
        String key = EmailAddress.normalize(row.get(HrColumns.EMAIL_KLX));
        if (!key.isEmpty()) {
            fieldsByKey.put(key, new LinkedHashMap<>(row));
        }
    }

    private List<MovementInput> applicable(List<MovementInput> movements) {
        Set<String> seen = new HashSet<>();
        return movements.stream()
                .filter(movement -> IsoDate.parse(movement.effectiveDate()).map(date -> !date.isAfter(referenceDate)).orElse(false))
                .sorted(Comparator.comparing((MovementInput movement) -> IsoDate.parse(movement.effectiveDate()).orElseThrow())
                        .thenComparing(MovementInput::id))
                .filter(movement -> seen.add(movement.id()))
                .toList();
    }

    private static void apply(MovementInput movement, Map<String, Map<String, String>> fieldsByKey, Map<String, String> aliases,
            List<Finding> findings) {
        Map<String, String> after = parseAfter(movement.afterJson());
        String before = EmailAddress.normalize(movement.emailBefore());
        if (before.isEmpty()) {
            createPerson(after, fieldsByKey);
        } else if (fieldsByKey.containsKey(before)) {
            updatePerson(before, after, fieldsByKey, aliases);
        } else {
            findings.add(new Finding(FindingCode.MOVEMENT_TARGET_NOT_FOUND, SubjectType.MOVEMENT, movement.id(),
                    "No person is registered under the address before the movement."));
        }
    }

    private static void createPerson(Map<String, String> after, Map<String, Map<String, String>> fieldsByKey) {
        String key = EmailAddress.normalize(after.get(HrColumns.EMAIL_KLX));
        if (!key.isEmpty()) {
            fieldsByKey.put(key, new LinkedHashMap<>(after));
        }
    }

    private static void updatePerson(String before, Map<String, String> after, Map<String, Map<String, String>> fieldsByKey,
            Map<String, String> aliases) {
        Map<String, String> fields = fieldsByKey.remove(before);
        fields.putAll(after);
        String changed = EmailAddress.normalize(after.get(HrColumns.EMAIL_KLX));
        String key = changed.isEmpty() ? before : changed;
        fieldsByKey.put(key, fields);
        if (!key.equals(before)) {
            aliases.replaceAll((alias, target) -> target.equals(before) ? key : target);
            aliases.put(before, key);
        }
    }

    private static Map<String, String> parseAfter(String json) {
        Map<String, String> fields = new LinkedHashMap<>();
        JsonParserFactory.getJsonParser().parseMap(json).forEach((column, value) -> fields.put(column, value == null ? "" : String.valueOf(value)));
        return fields;
    }
}
