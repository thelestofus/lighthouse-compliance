package com.lighthouse.compliance.calculation.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Hierarchy(Map<String, String> managerByPerson, Map<String, List<String>> directReportsByManager,
        List<Finding> findings) {

    public Optional<String> managerOf(String personKey) {
        return Optional.ofNullable(managerByPerson.get(personKey));
    }

    public List<String> directReports(String managerKey) {
        return directReportsByManager.getOrDefault(managerKey, List.of());
    }
}
