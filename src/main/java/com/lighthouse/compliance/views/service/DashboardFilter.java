package com.lighthouse.compliance.views.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record DashboardFilter(String businessUnit, String category, UUID personId) {

    public static DashboardFilter of(String businessUnit, String category, UUID personId) {
        return new DashboardFilter(blankToNull(businessUnit), blankToNull(category), personId);
    }

    public boolean isCompany() {
        return businessUnit == null && category == null && personId == null;
    }

    public String scopeKey() {
        List<String> parts = new ArrayList<>();
        if (businessUnit != null) {
            parts.add(slug(businessUnit));
        }
        if (category != null) {
            parts.add("category-" + slug(category));
        }
        if (personId != null) {
            parts.add("person-" + personId);
        }
        return parts.isEmpty() ? DashboardQueries.COMPANY_SCOPE : String.join("_", parts);
    }

    public String cacheScope() {
        return "bu=" + nullToEmpty(businessUnit) + "|category=" + nullToEmpty(category) + "|person=" + nullToEmpty(personId);
    }

    private static String slug(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String nullToEmpty(Object value) {
        return value == null ? "" : value.toString();
    }
}
