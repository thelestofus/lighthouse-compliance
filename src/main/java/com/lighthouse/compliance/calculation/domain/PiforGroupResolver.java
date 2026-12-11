package com.lighthouse.compliance.calculation.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PiforGroupResolver {

    private static final List<PiforRule> RULES = List.of(
            new PiforRule(10, "KLx_Int", "Corporate Services", "head of|codir", "CS - Risk (HeadOf)"),
            new PiforRule(20, "KLx_Int", "Corporate Services", "risk.*assistant", "CS - Risk (Assistant)"),
            new PiforRule(25, "KLx_Int", "CACIB", "prm", "PRM CACIB"),
            new PiforRule(30, "KLx_Int", "*", "head of|prm|sourcing|facilities|procurement",
                    "HeadOf+PRM+Sourcing+Facilities+Procurement"),
            new PiforRule(40, "KLx_Int", "Corporate Services", ".*", "CS-All"),
            new PiforRule(50, "KLx_Int", "CACIB", ".*", "Operational CACIB"),
            new PiforRule(60, "KLx_Int", "*", ".*", "Operational (w/o CACIB)"),
            new PiforRule(70, "KLx_Ext", "CACIB", ".*", "KLx-ext CACIB"),
            new PiforRule(80, "KLx_Ext", "*", ".*", "KLx-ext (W/o CACIB)")).stream()
            .sorted(Comparator.comparingInt(PiforRule::priority))
            .toList();

    private final RoleRegexMode mode;

    public PiforGroupResolver(RoleRegexMode mode) {
        this.mode = mode;
    }

    public Optional<String> resolve(PersonProfile person) {
        return RULES.stream().filter(rule -> rule.appliesTo(person, mode)).map(PiforRule::group).findFirst();
    }

    public PiforAssignment assign(Collection<PersonProfile> people) {
        Map<String, String> groups = new LinkedHashMap<>();
        List<Finding> findings = new ArrayList<>();
        for (PersonProfile person : people) {
            resolve(person).ifPresentOrElse(group -> groups.put(person.key(), group), () -> findings.add(
                    Finding.person(FindingCode.NO_PIFOR_GROUP, person.key(), "No PIFOR rule matches the person.")));
        }
        return new PiforAssignment(groups, findings);
    }
}
