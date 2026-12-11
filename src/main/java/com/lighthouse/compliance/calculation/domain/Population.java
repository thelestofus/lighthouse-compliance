package com.lighthouse.compliance.calculation.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Population(Map<String, PersonProfile> peopleByKey, Map<String, String> aliases, List<Finding> findings) {

    public Collection<PersonProfile> people() {
        return peopleByKey.values();
    }

    public Optional<PersonProfile> find(String key) {
        return Optional.ofNullable(peopleByKey.get(key));
    }

    public Optional<PersonProfile> findIncludingAliases(String key) {
        return find(key).or(() -> Optional.ofNullable(aliases.get(key)).flatMap(this::find));
    }
}
