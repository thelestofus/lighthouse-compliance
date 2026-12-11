package com.lighthouse.compliance.views.service;

import java.util.UUID;

public record DashboardFilter(String businessUnit, String category, UUID personId) {

    public static DashboardFilter of(String businessUnit, String category, UUID personId) {
        return new DashboardFilter(blankToNull(businessUnit), blankToNull(category), personId);
    }

    public boolean isCompany() {
        return businessUnit == null && category == null && personId == null;
    }

    public String cacheScope() {
        return "bu=" + nullToEmpty(businessUnit) + "|category=" + nullToEmpty(category) + "|person=" + nullToEmpty(personId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String nullToEmpty(Object value) {
        return value == null ? "" : value.toString();
    }
}
