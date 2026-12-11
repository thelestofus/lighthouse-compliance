package com.lighthouse.compliance.calculation.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class HierarchyBuilder {

    public Hierarchy build(Population population) {
        List<Finding> findings = new ArrayList<>();
        Map<String, String> managers = linkManagers(population, findings);
        removeCycles(managers, findings);
        return new Hierarchy(managers, directReports(population, managers), findings);
    }

    private static Map<String, String> linkManagers(Population population, List<Finding> findings) {
        Map<String, String> managers = new LinkedHashMap<>();
        Map<String, Integer> unresolved = new TreeMap<>();
        for (PersonProfile person : population.people()) {
            String address = EmailAddress.normalize(person.field(HrColumns.MANAGER_EMAIL));
            if (address.isEmpty()) {
                continue;
            }
            if (address.equals(person.key())) {
                findings.add(Finding.person(FindingCode.SELF_MANAGER, person.key(), "The person is listed as their own manager."));
            } else if (population.find(address).isPresent()) {
                managers.put(person.key(), address);
            } else {
                unresolved.merge(address, 1, Integer::sum);
            }
        }
        unresolved.forEach((address, count) -> findings.add(new Finding(FindingCode.UNRESOLVED_MANAGER,
                SubjectType.MANAGER_ADDRESS, address, "Referenced by " + count + " people.")));
        return managers;
    }

    private static void removeCycles(Map<String, String> managers, List<Finding> findings) {
        Set<String> done = new HashSet<>();
        for (String start : new TreeSet<>(managers.keySet())) {
            List<String> path = new ArrayList<>();
            String current = start;
            while (current != null && !done.contains(current) && !path.contains(current)) {
                path.add(current);
                current = managers.get(current);
            }
            if (current != null && path.contains(current)) {
                cutCycle(path.subList(path.indexOf(current), path.size()), managers, findings);
            }
            done.addAll(path);
        }
    }

    private static void cutCycle(List<String> cycle, Map<String, String> managers, List<Finding> findings) {
        String smallest = Collections.min(cycle);
        managers.remove(smallest);
        findings.add(Finding.person(FindingCode.MANAGER_CYCLE, smallest,
                "The manager link is removed from a cycle of " + cycle.size() + " people."));
    }

    private static Map<String, List<String>> directReports(Population population, Map<String, String> managers) {
        return population.people().stream()
                .filter(PersonProfile::active)
                .filter(person -> managers.containsKey(person.key()))
                .collect(Collectors.groupingBy(person -> managers.get(person.key()),
                        Collectors.mapping(PersonProfile::key, Collectors.toList())));
    }
}
