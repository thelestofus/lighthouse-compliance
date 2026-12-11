package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class ObligationBuilder {

    private final CourseCatalog catalog;
    private final PiforGroupCodes groupCodes;
    private final EvidenceIndex evidence;

    public ObligationBuilder(CourseCatalog catalog, PiforGroupCodes groupCodes, EvidenceIndex evidence) {
        this.catalog = catalog;
        this.groupCodes = groupCodes;
        this.evidence = evidence;
    }

    public ObligationPlan build(Collection<PersonProfile> eligiblePeople, Map<String, String> groupByPerson) {
        return piforObligations(eligiblePeople, groupByPerson);
    }

    private ObligationPlan piforObligations(Collection<PersonProfile> people, Map<String, String> groupByPerson) {
        Map<String, Obligation> obligations = new LinkedHashMap<>();
        Map<String, Integer> unmappedCodes = new TreeMap<>();
        List<Finding> findings = new ArrayList<>();
        for (PersonProfile person : people) {
            for (String code : groupCodes.codes(groupByPerson.getOrDefault(person.key(), ""))) {
                Optional<PiforMapping> mapping = catalog.mapping(code);
                if (mapping.isEmpty()) {
                    unmappedCodes.merge(code, 1, Integer::sum);
                    continue;
                }
                obligation(person, mapping.get(), findings).ifPresent(obligation -> obligations.merge(
                        person.key() + "|" + obligation.courseId(), obligation, ObligationBuilder::earliest));
            }
        }
        unmappedCodes.forEach((code, count) -> findings.add(new Finding(FindingCode.PIFOR_CODE_UNMAPPED, SubjectType.PIFOR_CODE,
                code, "Unmapped for " + count + " people.")));
        return new ObligationPlan(List.copyOf(obligations.values()), findings);
    }

    private Optional<Obligation> obligation(PersonProfile person, PiforMapping mapping, List<Finding> findings) {
        Optional<LocalDate> registrationEnd = evidence.evidence(person.key(), mapping.courseId()).earliestRegistrationEnd();
        if (registrationEnd.isPresent()) {
            return Optional.of(new Obligation(person.key(), mapping.courseId(), ObligationKind.PIFOR, registrationEnd.get(),
                    DeadlineSource.IFCAM_END_OF_REGISTRATION));
        }
        Optional<LocalDate> base = person.date(HrColumns.INTERNALIZATION_DATE).or(() -> person.date(HrColumns.ENTRY_DATE));
        if (base.isEmpty()) {
            findings.add(Finding.person(FindingCode.NO_BASE_DATE, person.key(), "No base date for course " + mapping.courseId() + "."));
            return Optional.empty();
        }
        return Optional.of(new Obligation(person.key(), mapping.courseId(), ObligationKind.PIFOR,
                base.get().plusDays(mapping.initialDeadlineDays()), DeadlineSource.ENTRY_PLUS_DAYS));
    }

    private static Obligation earliest(Obligation first, Obligation second) {
        return second.deadline().isBefore(first.deadline()) ? second : first;
    }
}
