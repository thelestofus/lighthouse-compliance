package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.EmailAddress;
import com.lighthouse.compliance.calculation.domain.PersonProfile;
import com.lighthouse.compliance.calculation.domain.Population;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class DirectoryReconciler {

    private final HrDirectoryValues hr;
    private final IfcamRules rules;
    private final ExistingRowRefresher refresher;
    private final NewJoinerFactory joiners;
    private final List<SyncException> exceptions = new ArrayList<>();
    private int quarantined;

    DirectoryReconciler(HrDirectoryValues hr, IfcamRules rules) {
        this.hr = hr;
        this.rules = rules;
        this.refresher = new ExistingRowRefresher(hr);
        this.joiners = new NewJoinerFactory(hr, rules);
    }

    List<Slot> reconcile(List<DirectoryRow> previous, Population population) {
        Set<String> claimed = new HashSet<>();
        List<Slot> existing = previous.stream().map(row -> classify(row, population, claimed)).toList();
        List<Slot> additions = additions(population, claimed, previous);
        List<Slot> exported = new ArrayList<>(existing.stream().filter(Slot::exported).toList());
        exported.addAll(additions);
        Map<String, Slot> managed = new ManagerAssigner(exported, population, rules, hr, exceptions).assign().stream()
                .collect(Collectors.toMap(Slot::externalId, slot -> slot));
        List<Slot> all = new ArrayList<>(existing.stream().map(slot -> slot.exported() ? managed.get(slot.externalId()) : slot).toList());
        additions.forEach(slot -> all.add(managed.get(slot.externalId())));
        return all;
    }

    List<SyncException> exceptions() {
        return exceptions;
    }

    int quarantined() {
        return quarantined;
    }

    private Slot classify(DirectoryRow row, Population population, Set<String> claimed) {
        Optional<PersonProfile> match = population.findIncludingAliases(EmailAddress.normalize(row.get(DirectoryColumns.MAIL)));
        if (match.isEmpty()) {
            return preserved(row, Optional.empty(), ExceptionCode.ABSENT_FROM_HR, "No HR record and no departure evidence.");
        }
        PersonProfile person = match.get();
        if (!claimed.add(person.key())) {
            return preserved(row, Optional.empty(), ExceptionCode.DUPLICATE_IDENTITY, "Another directory row already maps to the same person.");
        }
        if (!person.active()) {
            return Slot.existing(row, match, row, SlotState.REMOVED);
        }
        if (!person.buSupported()) {
            return preserved(row, match, ExceptionCode.UNKNOWN_BU_PRESERVED, "The primary business unit is not in the structure referential.");
        }
        checkPifor(row.externalId(), person);
        return Slot.existing(row, match, refresher.refresh(row, person), SlotState.REFRESHED);
    }

    private void checkPifor(String externalId, PersonProfile person) {
        if (hr.piforCodes(person).isEmpty()) {
            exceptions.add(new SyncException(externalId, ExceptionCode.PIFOR_NOT_RESOLVED, DirectoryColumns.PIFOR_CODES,
                    "No PIFOR rule or code list applies; the previous codes are kept."));
        }
    }

    private Slot preserved(DirectoryRow row, Optional<PersonProfile> person, ExceptionCode code, String detail) {
        exceptions.add(new SyncException(row.externalId(), code, "", detail));
        return Slot.existing(row, person, row, SlotState.PRESERVED);
    }

    private List<Slot> additions(Population population, Set<String> claimed, List<DirectoryRow> previous) {
        Set<String> takenIds = previous.stream().map(DirectoryRow::externalId).collect(Collectors.toCollection(HashSet::new));
        List<PersonProfile> candidates = population.people().stream()
                .filter(person -> person.active() && !claimed.contains(person.key()))
                .filter(this::admitted)
                .toList();
        Map<String, Long> occurrences = candidates.stream().collect(Collectors.groupingBy(joiners::externalId, Collectors.counting()));
        return candidates.stream()
                .filter(person -> !conflicts(person, takenIds, occurrences))
                .map(this::addition)
                .sorted(Comparator.comparing(Slot::externalId))
                .toList();
    }

    private Slot addition(PersonProfile person) {
        checkPifor(joiners.externalId(person), person);
        return Slot.added(person, joiners.create(person));
    }

    private boolean admitted(PersonProfile person) {
        if (hr.code(person).isEmpty()) {
            quarantine(joiners.externalId(person), ExceptionCode.MISSING_CODE_QUARANTINED, "The new record has no Internal or External KLx code.");
            return false;
        }
        if (!person.buSupported()) {
            quarantine(joiners.externalId(person), ExceptionCode.UNKNOWN_BU_QUARANTINED, "The primary business unit is not in the structure referential.");
            return false;
        }
        return true;
    }

    private boolean conflicts(PersonProfile person, Set<String> takenIds, Map<String, Long> occurrences) {
        String id = joiners.externalId(person);
        if (takenIds.contains(id) || occurrences.get(id) > 1) {
            exceptions.add(new SyncException(id, ExceptionCode.GENERATED_ID_CONFLICT, DirectoryColumns.EXTERNAL_ID,
                    "The generated ExternalId collides with another record."));
            return true;
        }
        return false;
    }

    private void quarantine(String subject, ExceptionCode code, String detail) {
        quarantined++;
        exceptions.add(new SyncException(subject, code, "", detail));
    }
}
