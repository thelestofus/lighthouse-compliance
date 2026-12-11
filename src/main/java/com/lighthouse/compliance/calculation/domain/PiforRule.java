package com.lighthouse.compliance.calculation.domain;

import java.util.regex.Pattern;

record PiforRule(int priority, String category, String businessUnit, String roleRegex, String group) {

    private static final String ANY_BUSINESS_UNIT = "*";

    boolean appliesTo(PersonProfile person, RoleRegexMode mode) {
        return category.equals(person.category())
                && (ANY_BUSINESS_UNIT.equals(businessUnit) || businessUnit.equals(person.primaryBu()))
                && matchesRole(person.field(HrColumns.ROLE), mode);
    }

    private boolean matchesRole(String role, RoleRegexMode mode) {
        var matcher = Pattern.compile(roleRegex, Pattern.CASE_INSENSITIVE).matcher(role);
        return mode == RoleRegexMode.CONTAINS ? matcher.find() : matcher.matches();
    }
}
