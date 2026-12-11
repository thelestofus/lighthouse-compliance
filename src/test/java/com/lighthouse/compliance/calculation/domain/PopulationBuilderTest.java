package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PopulationBuilderTest {

    private static Population build(List<Map<String, String>> rows, List<MovementInput> movements) {
        return new PopulationBuilder(Hr.REFERENCE, Hr.BUS).build(rows, movements);
    }

    @Test
    void entryOnTheReferenceDateIsActiveAndLeaveOnTheReferenceDateIsNot() {
        Population population = build(List.of(
                Hr.active("starts@example.invalid", "Entry Date", "2026-12-10"),
                Hr.active("leaves@example.invalid", "Leave Date", "2026-12-10"),
                Hr.active("future@example.invalid", "Entry Date", "2026-12-11"),
                Hr.active("leaving@example.invalid", "Leave Date", "2026-12-11T00:00:00"),
                Hr.active("flag@example.invalid", "Is Active", "false")), List.of());

        assertThat(population.find("starts@example.invalid").orElseThrow().active()).isTrue();
        assertThat(population.find("leaves@example.invalid").orElseThrow().active()).isFalse();
        assertThat(population.find("future@example.invalid").orElseThrow().active()).isFalse();
        assertThat(population.find("leaving@example.invalid").orElseThrow().active()).isTrue();
        assertThat(population.find("flag@example.invalid").orElseThrow().active()).isFalse();
    }

    @Test
    void keysAreTrimmedAndLowercased() {
        Population population = build(List.of(Hr.active("  Ana.Silva@Example.Invalid ")), List.of());

        assertThat(population.peopleByKey()).containsOnlyKeys("ana.silva@example.invalid");
    }

    @Test
    void categoryAndPrimaryBusinessUnitFollowTheRules() {
        Population population = build(List.of(
                Hr.active("a@example.invalid", "Business Unit", "AZQORE BPO, CACIB", "Other BU", "CACIB"),
                Hr.active("b@example.invalid", "Employee Type", "External", "Business Unit", "Nowhere"),
                Hr.active("c@example.invalid", "Business Unit", "", "Other BU", "CACIB")), List.of());

        PersonProfile first = population.find("a@example.invalid").orElseThrow();
        assertThat(first.primaryBu()).isEqualTo("AZQORE");
        assertThat(first.buSupported()).isTrue();
        assertThat(first.category()).isEqualTo("KLx_Int");
        PersonProfile second = population.find("b@example.invalid").orElseThrow();
        assertThat(second.category()).isEqualTo("KLx_Ext");
        assertThat(second.buSupported()).isFalse();
        assertThat(second.businessUnitBucket()).isEqualTo("Unknown");
        assertThat(population.find("c@example.invalid").orElseThrow().buSupported()).isFalse();
    }

    @Test
    void movementCreatesAPersonWhenTheBeforeAddressIsEmpty() {
        MovementInput movement = new MovementInput("M1", "2026-12-02", "",
                "{\"Email K Lx\":\"New@Example.invalid\",\"Is Active\":true,\"Leave Date\":null,\"Employee Type\":\"Internal\"}");

        Population population = build(List.of(), List.of(movement));

        PersonProfile created = population.find("new@example.invalid").orElseThrow();
        assertThat(created.field("Is Active")).isEqualTo("true");
        assertThat(created.field("Leave Date")).isEmpty();
        assertThat(created.active()).isTrue();
    }

    @Test
    void movementMovesThePersonAndKeepsTheOldAddressAsAlias() {
        MovementInput movement = new MovementInput("M2", "2026-12-02", "Old@Example.invalid",
                "{\"Email K Lx\":\"old.int@example.invalid\",\"Employee Type\":\"Internal\",\"Is Active\":false}");

        Population population = build(List.of(Hr.active("old@example.invalid", "Employee Type", "External")), List.of(movement));

        assertThat(population.peopleByKey()).containsOnlyKeys("old.int@example.invalid");
        assertThat(population.aliases()).containsEntry("old@example.invalid", "old.int@example.invalid");
        PersonProfile moved = population.find("old.int@example.invalid").orElseThrow();
        assertThat(moved.category()).isEqualTo("KLx_Int");
        assertThat(moved.field("Is Active")).isEqualTo("false");
        assertThat(moved.active()).isFalse();
    }

    @Test
    void movementAfterTheReferenceDateIsNotApplied() {
        MovementInput movement = new MovementInput("M3", "2026-12-11", "p@example.invalid", "{\"Employee Type\":\"External\"}");

        Population population = build(List.of(Hr.active("p@example.invalid")), List.of(movement));

        assertThat(population.find("p@example.invalid").orElseThrow().category()).isEqualTo("KLx_Int");
    }

    @Test
    void movementEffectiveOnTheReferenceDateIsApplied() {
        MovementInput movement = new MovementInput("M3", "2026-12-10T09:00:00", "p@example.invalid",
                "{\"Employee Type\":\"External\"}");

        Population population = build(List.of(Hr.active("p@example.invalid")), List.of(movement));

        assertThat(population.find("p@example.invalid").orElseThrow().category()).isEqualTo("KLx_Ext");
    }

    @Test
    void eachMovementIdIsAppliedOnceAndInDateOrder() {
        MovementInput late = new MovementInput("M9", "2026-12-05", "p@example.invalid", "{\"Role\":\"Late\"}");
        MovementInput early = new MovementInput("M5", "2026-12-01", "p@example.invalid", "{\"Role\":\"Early\"}");
        MovementInput duplicate = new MovementInput("M5", "2026-12-06", "p@example.invalid", "{\"Role\":\"Duplicate\"}");

        Population population = build(List.of(Hr.active("p@example.invalid")), List.of(late, duplicate, early));

        assertThat(population.find("p@example.invalid").orElseThrow().field("Role")).isEqualTo("Late");
    }

    @Test
    void movementWithoutATargetIsReported() {
        MovementInput movement = new MovementInput("M7", "2026-12-02", "nobody@example.invalid", "{\"Role\":\"X\"}");

        Population population = build(List.of(Hr.active("p@example.invalid")), List.of(movement));

        assertThat(population.findings()).containsExactly(new Finding(FindingCode.MOVEMENT_TARGET_NOT_FOUND, SubjectType.MOVEMENT,
                "M7", "No person is registered under the address before the movement."));
        assertThat(population.peopleByKey()).containsOnlyKeys("p@example.invalid");
    }

    @Test
    void referenceDateChangesTheActivePopulation() {
        Population population = new PopulationBuilder(LocalDate.of(2026, 1, 1), Hr.BUS)
                .build(List.of(Hr.active("p@example.invalid")), List.of());

        assertThat(population.find("p@example.invalid").orElseThrow().active()).isFalse();
    }
}
