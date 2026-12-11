package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record PersonProfile(String key, Map<String, String> fields, boolean active, String category, String primaryBu,
        boolean buSupported) {

    private static final String INTERNAL = "Internal";

    public static PersonProfile of(String key, Map<String, String> fields, LocalDate referenceDate, Set<String> supportedBus) {
        String primaryBu = BusinessUnits.primary(fields.get(HrColumns.BUSINESS_UNIT));
        String category = INTERNAL.equals(text(fields, HrColumns.EMPLOYEE_TYPE)) ? "KLx_Int" : "KLx_Ext";
        boolean supported = !primaryBu.isEmpty() && supportedBus.contains(primaryBu);
        return new PersonProfile(key, Map.copyOf(fields), isActive(fields, referenceDate), category, primaryBu, supported);
    }

    public String field(String column) {
        return text(fields, column);
    }

    public Optional<LocalDate> date(String column) {
        return IsoDate.parse(field(column));
    }

    public String businessUnitBucket() {
        return buSupported ? primaryBu : BusinessUnits.UNKNOWN;
    }

    private static boolean isActive(Map<String, String> fields, LocalDate referenceDate) {
        String flag = text(fields, HrColumns.IS_ACTIVE).toLowerCase();
        boolean flagged = flag.equals("true") || flag.equals("1");
        boolean started = IsoDate.parse(text(fields, HrColumns.ENTRY_DATE)).map(date -> !date.isAfter(referenceDate)).orElse(true);
        boolean notLeft = IsoDate.parse(text(fields, HrColumns.LEAVE_DATE)).map(date -> date.isAfter(referenceDate)).orElse(true);
        return flagged && started && notLeft;
    }

    private static String text(Map<String, String> fields, String column) {
        String value = fields.get(column);
        return value == null ? "" : value.strip();
    }
}
