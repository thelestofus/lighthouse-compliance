package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PiforGroupResolverTest {

    private static final PiforGroupResolver CONTAINS = new PiforGroupResolver(RoleRegexMode.CONTAINS);
    private static final PiforGroupResolver FULL_MATCH = new PiforGroupResolver(RoleRegexMode.FULL_MATCH);

    private static PersonProfile person(String type, String bu, String role) {
        return Hr.profile(Hr.active("p@example.invalid", "Employee Type", type, "Business Unit", bu, "Role", role));
    }

    @Test
    void headOfInCorporateServicesTakesPriority10() {
        assertThat(CONTAINS.resolve(person("Internal", "Corporate Services", "Head Of IT"))).contains("CS - Risk (HeadOf)");
    }

    @Test
    void riskAssistantInCorporateServicesMatchesPriority20() {
        assertThat(CONTAINS.resolve(person("Internal", "Corporate Services", "Risk Senior Assistant"))).contains("CS - Risk (Assistant)");
    }

    @Test
    void prmInCacibTakesPriority25() {
        assertThat(CONTAINS.resolve(person("Internal", "CACIB", "PRM Lead"))).contains("PRM CACIB");
    }

    @Test
    void headOfInAnotherBusinessUnitTakesPriority30() {
        assertThat(CONTAINS.resolve(person("Internal", "AZQORE", "Head Of Sourcing")))
                .contains("HeadOf+PRM+Sourcing+Facilities+Procurement");
    }

    @Test
    void remainingInternalRulesFollowCatchAllOrder() {
        assertThat(CONTAINS.resolve(person("Internal", "Corporate Services", "Analyst"))).contains("CS-All");
        assertThat(CONTAINS.resolve(person("Internal", "CACIB", "Analyst"))).contains("Operational CACIB");
        assertThat(CONTAINS.resolve(person("Internal", "AZQORE", "Analyst"))).contains("Operational (w/o CACIB)");
    }

    @Test
    void externalRulesAndEmptyRole() {
        assertThat(CONTAINS.resolve(person("External", "CACIB", ""))).contains("KLx-ext CACIB");
        assertThat(CONTAINS.resolve(person("External", "AZQORE", ""))).contains("KLx-ext (W/o CACIB)");
    }

    @Test
    void containsAndFullMatchDifferOnHeadOfIt() {
        PersonProfile headOfIt = person("Internal", "Corporate Services", "Head Of IT");

        assertThat(CONTAINS.resolve(headOfIt)).contains("CS - Risk (HeadOf)");
        assertThat(FULL_MATCH.resolve(headOfIt)).contains("CS-All");
    }

    @Test
    void roleRegexIsCaseInsensitive() {
        assertThat(CONTAINS.resolve(person("Internal", "AZQORE", "CODIR member"))).contains("Operational (w/o CACIB)");
        assertThat(CONTAINS.resolve(person("Internal", "Corporate Services", "CODIR member"))).contains("CS - Risk (HeadOf)");
    }

    @Test
    void assignMapsEachPersonToTheirGroup() {
        PersonProfile analyst = person("Internal", "AZQORE", "Analyst");

        PiforAssignment assignment = CONTAINS.assign(List.of(analyst));

        assertThat(assignment.groupByPerson()).containsOnly(Map.entry("p@example.invalid", "Operational (w/o CACIB)"));
        assertThat(assignment.findings()).isEmpty();
    }
}
