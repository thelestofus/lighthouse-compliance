package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class HierarchyBuilderTest {

    @Test
    void managerIsTheExistingPersonAndDirectReportsAreActiveOnly() {
        Population population = Hr.population(
                Hr.active("boss@example.invalid"),
                Hr.active("a@example.invalid", "Manager Email", " Boss@Example.invalid "),
                Hr.active("b@example.invalid", "Manager Email", "boss@example.invalid"),
                Hr.active("gone@example.invalid", "Manager Email", "boss@example.invalid", "Is Active", "false"));

        Hierarchy hierarchy = new HierarchyBuilder().build(population);

        assertThat(hierarchy.managerOf("a@example.invalid")).contains("boss@example.invalid");
        assertThat(hierarchy.managerOf("boss@example.invalid")).isEmpty();
        assertThat(hierarchy.directReports("boss@example.invalid")).containsExactlyInAnyOrder("a@example.invalid", "b@example.invalid");
        assertThat(hierarchy.findings()).isEmpty();
    }

    @Test
    void unknownManagerIsCountedPerAddressWithoutPersonalData() {
        Population population = Hr.population(
                Hr.active("a@example.invalid", "Manager Email", "external@example.invalid"),
                Hr.active("b@example.invalid", "Manager Email", "External@example.invalid"));

        Hierarchy hierarchy = new HierarchyBuilder().build(population);

        assertThat(hierarchy.managerOf("a@example.invalid")).isEmpty();
        assertThat(hierarchy.findings()).containsExactly(new Finding(FindingCode.UNRESOLVED_MANAGER, SubjectType.MANAGER_ADDRESS,
                "external@example.invalid", "Referenced by 2 people."));
    }

    @Test
    void selfManagerIsRemovedAndReported() {
        Population population = Hr.population(Hr.active("a@example.invalid", "Manager Email", "a@example.invalid"));

        Hierarchy hierarchy = new HierarchyBuilder().build(population);

        assertThat(hierarchy.managerOf("a@example.invalid")).isEmpty();
        assertThat(hierarchy.findings()).extracting(Finding::code).containsExactly(FindingCode.SELF_MANAGER);
    }

    @Test
    void cycleIsCutAtThePersonWithTheSmallestKey() {
        Population population = Hr.population(
                Hr.active("b@example.invalid", "Manager Email", "a@example.invalid"),
                Hr.active("a@example.invalid", "Manager Email", "b@example.invalid"),
                Hr.active("c@example.invalid", "Manager Email", "a@example.invalid"));

        Hierarchy hierarchy = new HierarchyBuilder().build(population);

        assertThat(hierarchy.managerOf("a@example.invalid")).isEmpty();
        assertThat(hierarchy.managerOf("b@example.invalid")).contains("a@example.invalid");
        assertThat(hierarchy.managerOf("c@example.invalid")).contains("a@example.invalid");
        assertThat(hierarchy.findings()).containsExactly(Finding.person(FindingCode.MANAGER_CYCLE, "a@example.invalid",
                "The manager link is removed from a cycle of 2 people."));
        assertThat(hierarchy.directReports("a@example.invalid")).containsExactlyInAnyOrder("b@example.invalid", "c@example.invalid");
        assertThat(hierarchy.directReports("b@example.invalid")).isEqualTo(List.of());
    }
}
