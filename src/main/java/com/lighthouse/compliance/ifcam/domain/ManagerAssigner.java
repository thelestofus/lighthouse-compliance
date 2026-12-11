package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.EmailAddress;
import com.lighthouse.compliance.calculation.domain.PersonProfile;
import com.lighthouse.compliance.calculation.domain.Population;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class ManagerAssigner {

    private final List<Slot> slots;
    private final Population population;
    private final IfcamRules rules;
    private final HrDirectoryValues hr;
    private final List<SyncException> exceptions;
    private final Set<String> exportedIds = new HashSet<>();
    private final Map<String, String> idByPersonKey = new HashMap<>();

    ManagerAssigner(List<Slot> slots, Population population, IfcamRules rules, HrDirectoryValues hr, List<SyncException> exceptions) {
        this.slots = slots;
        this.population = population;
        this.rules = rules;
        this.hr = hr;
        this.exceptions = exceptions;
        slots.forEach(slot -> {
            exportedIds.add(slot.externalId());
            slot.person().ifPresent(person -> idByPersonKey.put(person.key(), slot.externalId()));
        });
    }

    List<Slot> assign() {
        Map<String, String> managerById = new LinkedHashMap<>();
        slots.forEach(slot -> managerById.put(slot.externalId(), managerOf(slot)));
        clearCycles(managerById);
        return slots.stream().map(slot -> slot.withRow(slot.row().with(DirectoryColumns.MANAGER, managerById.get(slot.externalId()))))
                .toList();
    }

    private String managerOf(Slot slot) {
        return slot.state() == SlotState.PRESERVED ? preservedManager(slot) : refreshedManager(slot);
    }

    private String preservedManager(Slot slot) {
        String current = slot.row().get(DirectoryColumns.MANAGER);
        if (current.isEmpty() || isUsable(current, slot.externalId())) {
            return current;
        }
        report(slot.externalId(), ExceptionCode.MANAGER_REFERENCE_CLEARED, "The preserved manager is not in the final export.");
        return "";
    }

    private String refreshedManager(Slot slot) {
        PersonProfile person = slot.person().orElseThrow();
        String hrEmail = EmailAddress.normalize(hr.managerEmail(person));
        Optional<String> current = population.findIncludingAliases(hrEmail).filter(PersonProfile::active)
                .map(manager -> idByPersonKey.get(manager.key()))
                .filter(id -> isUsable(id, slot.externalId()));
        if (current.isPresent()) {
            return current.get();
        }
        String previous = slot.previous().map(row -> row.get(DirectoryColumns.MANAGER)).orElse("");
        if (hrEmail.isEmpty() && rules.emptyManagerPolicy() == EmptyManagerPolicy.KEEP_PREVIOUS && isUsable(previous, slot.externalId())) {
            return previous;
        }
        return fallback(slot.externalId());
    }

    private String fallback(String externalId) {
        if (isUsable(rules.fallbackManagerId(), externalId)) {
            return rules.fallbackManagerId();
        }
        report(externalId, ExceptionCode.MANAGER_EMPTY, "No active manager and the fallback manager cannot be used.");
        return "";
    }

    private boolean isUsable(String managerId, String externalId) {
        return managerId != null && !managerId.isEmpty() && !managerId.equals(externalId) && exportedIds.contains(managerId);
    }

    private void clearCycles(Map<String, String> managerById) {
        List<String> order = new ArrayList<>(managerById.keySet());
        Optional<List<String>> cycle = findCycle(order, managerById);
        while (cycle.isPresent()) {
            String oldest = cycle.get().stream().min(Comparator.comparingInt(order::indexOf)).orElseThrow();
            managerById.put(oldest, "");
            report(oldest, ExceptionCode.MANAGER_CYCLE, "The manager edge was cleared to break a cycle.");
            cycle = findCycle(order, managerById);
        }
    }

    private static Optional<List<String>> findCycle(List<String> order, Map<String, String> managerById) {
        for (String start : order) {
            Set<String> path = new LinkedHashSet<>();
            String current = start;
            while (current != null && !current.isEmpty() && managerById.containsKey(current)) {
                if (!path.add(current)) {
                    List<String> members = new ArrayList<>(path);
                    return Optional.of(members.subList(members.indexOf(current), members.size()));
                }
                current = managerById.get(current);
            }
        }
        return Optional.empty();
    }

    private void report(String externalId, ExceptionCode code, String detail) {
        exceptions.add(new SyncException(externalId, code, DirectoryColumns.MANAGER, detail));
    }
}
