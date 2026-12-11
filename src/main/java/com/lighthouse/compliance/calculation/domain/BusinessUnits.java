package com.lighthouse.compliance.calculation.domain;

import java.util.Map;

public final class BusinessUnits {

    public static final String UNKNOWN = "Unknown";

    private static final Map<String, String> ALIASES = Map.of(
            "AZQORE BPO", "AZQORE", "CAIWE Client Data", "CAIWM", "CAA - OneShot", "One Shot");

    private BusinessUnits() {
    }

    public static String bucket(boolean supported, String primaryBu) {
        return supported && primaryBu != null ? primaryBu : UNKNOWN;
    }

    public static String primary(String businessUnit) {
        String first = businessUnit == null ? "" : businessUnit.split(",", -1)[0].strip();
        return ALIASES.getOrDefault(first, first);
    }
}
