package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.entity.Person;
import com.lighthouse.compliance.calculation.repository.PersonRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonRegistry {

    private static final int LOOKUP_CHUNK = 1000;

    private final PersonRepository people;

    public Map<String, UUID> idsFor(Collection<String> emailKeys) {
        List<String> keys = new ArrayList<>(new LinkedHashSet<>(emailKeys));
        Map<String, UUID> ids = new HashMap<>();
        for (int from = 0; from < keys.size(); from += LOOKUP_CHUNK) {
            List<String> chunk = keys.subList(from, Math.min(keys.size(), from + LOOKUP_CHUNK));
            people.findByEmailKeyIn(chunk).forEach(person -> ids.put(person.getEmailKey(), person.getId()));
        }
        List<Person> created = people.saveAllAndFlush(keys.stream().filter(key -> !ids.containsKey(key)).map(Person::new).toList());
        created.forEach(person -> ids.put(person.getEmailKey(), person.getId()));
        return ids;
    }
}
