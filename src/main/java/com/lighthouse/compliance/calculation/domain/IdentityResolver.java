package com.lighthouse.compliance.calculation.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class IdentityResolver {

    private static final List<String> ADDRESS_COLUMNS = List.of(HrColumns.EMAIL_KLX, HrColumns.EMAIL, HrColumns.CLIENT_EMAIL);
    private static final String PERSON_REFERENCE = "PersonReference";

    private final Map<String, Set<String>> peopleByAddress = new HashMap<>();

    public IdentityResolver(Population population, List<Map<String, String>> contractHistory) {
        population.people().forEach(person -> indexAddresses(person.key(), person.fields()));
        population.aliases().forEach((alias, target) -> index(alias, target));
        contractHistory.forEach(row -> indexHistory(population, row));
    }

    public Identity resolve(String email) {
        Set<String> people = peopleByAddress.getOrDefault(EmailAddress.normalize(email), Set.of());
        if (people.isEmpty()) {
            return Identity.UNRESOLVED;
        }
        return people.size() > 1 ? Identity.CONFLICT : Identity.resolved(people.iterator().next());
    }

    private void indexHistory(Population population, Map<String, String> row) {
        population.findIncludingAliases(EmailAddress.normalize(row.get(PERSON_REFERENCE)))
                .ifPresent(person -> indexAddresses(person.key(), row));
    }

    private void indexAddresses(String personKey, Map<String, String> fields) {
        ADDRESS_COLUMNS.forEach(column -> index(fields.get(column), personKey));
    }

    private void index(String address, String personKey) {
        String normalized = EmailAddress.normalize(address);
        if (!normalized.isEmpty()) {
            peopleByAddress.computeIfAbsent(normalized, ignored -> new HashSet<>()).add(personKey);
        }
    }
}
