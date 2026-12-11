package com.lighthouse.compliance.calculation.domain;

import java.util.Optional;

public record KpiFilter(Optional<String> businessUnit, Optional<String> category, Optional<String> personKey) {

    public static KpiFilter none() {
        return new KpiFilter(Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static KpiFilter businessUnit(String businessUnit) {
        return new KpiFilter(Optional.of(businessUnit), Optional.empty(), Optional.empty());
    }

    public static KpiFilter category(String category) {
        return new KpiFilter(Optional.empty(), Optional.of(category), Optional.empty());
    }

    public static KpiFilter person(String personKey) {
        return new KpiFilter(Optional.empty(), Optional.empty(), Optional.of(personKey));
    }

    boolean accepts(PersonOutcome person) {
        return person.profile().active()
                && businessUnit.map(value -> value.equals(person.profile().businessUnitBucket())).orElse(true)
                && category.map(value -> value.equals(person.profile().category())).orElse(true)
                && personKey.map(value -> value.equals(person.profile().key())).orElse(true);
    }
}
