package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IdentityResolverTest {

    @Test
    void resolvesEveryHrAddressIgnoringCaseAndSpaces() {
        Population population = Hr.population(Hr.active("ana@example.invalid", "Email", "Ana.Personal@Example.invalid",
                "Client Email", "ana@client.invalid"));
        IdentityResolver resolver = new IdentityResolver(population, List.of());

        assertThat(resolver.resolve(" ANA@example.invalid ")).isEqualTo(Identity.resolved("ana@example.invalid"));
        assertThat(resolver.resolve("ana.personal@example.invalid")).isEqualTo(Identity.resolved("ana@example.invalid"));
        assertThat(resolver.resolve("ana@client.invalid")).isEqualTo(Identity.resolved("ana@example.invalid"));
        assertThat(resolver.resolve("other@example.invalid")).isEqualTo(Identity.UNRESOLVED);
        assertThat(resolver.resolve(null)).isEqualTo(Identity.UNRESOLVED);
        assertThat(resolver.resolve("")).isEqualTo(Identity.UNRESOLVED);
    }

    @Test
    void movementAliasPointsToTheMovedPerson() {
        MovementInput movement = new MovementInput("M1", "2026-12-02", "old@example.invalid", "{\"Email K Lx\":\"old.int@example.invalid\"}");
        Population population = new PopulationBuilder(Hr.REFERENCE, Hr.BUS)
                .build(List.of(Hr.active("old@example.invalid")), List.of(movement));
        IdentityResolver resolver = new IdentityResolver(population, List.of());

        assertThat(resolver.resolve("old@example.invalid")).isEqualTo(Identity.resolved("old.int@example.invalid"));
        assertThat(resolver.resolve("old.int@example.invalid")).isEqualTo(Identity.resolved("old.int@example.invalid"));
    }

    @Test
    void contractHistoryAddressesPointToTheReferencedPerson() {
        Population population = Hr.population(Hr.active("ana@example.invalid"));
        Map<String, String> history = Hr.row("PersonReference", "Ana@example.invalid", "Email K Lx", "ana.former@example.invalid",
                "Email", "ana.old@example.invalid");
        Map<String, String> orphan = Hr.row("PersonReference", "ghost@example.invalid", "Email", "ghost.old@example.invalid");
        IdentityResolver resolver = new IdentityResolver(population, List.of(history, orphan));

        assertThat(resolver.resolve("ana.former@example.invalid")).isEqualTo(Identity.resolved("ana@example.invalid"));
        assertThat(resolver.resolve("ana.old@example.invalid")).isEqualTo(Identity.resolved("ana@example.invalid"));
        assertThat(resolver.resolve("ghost.old@example.invalid")).isEqualTo(Identity.UNRESOLVED);
    }

    @Test
    void anAddressPointingToTwoPeopleIsAConflict() {
        Population population = Hr.population(
                Hr.active("ana@example.invalid", "Email", "shared@example.invalid"),
                Hr.active("bruno@example.invalid", "Client Email", "Shared@example.invalid"));
        IdentityResolver resolver = new IdentityResolver(population, List.of());

        assertThat(resolver.resolve("shared@example.invalid")).isEqualTo(Identity.CONFLICT);
        assertThat(resolver.resolve("ana@example.invalid").status()).isEqualTo(ResolutionStatus.RESOLVED);
    }
}
