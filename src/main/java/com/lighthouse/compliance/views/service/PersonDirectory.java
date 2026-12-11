package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.Person;
import com.lighthouse.compliance.calculation.repository.PersonRepository;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.imports.repository.SourceRecordRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonDirectory {

    private final PersonRepository people;
    private final SourceRecordRepository records;

    public Map<UUID, PersonCard> cards(Collection<UUID> personIds) {
        if (personIds.isEmpty()) {
            return Map.of();
        }
        List<Person> found = people.findAllById(personIds);
        Map<String, SourceRecord> hrByKey = records
                .findByDatasetTypeAndNaturalKeyIn(DatasetType.HR_EMPLOYEES, found.stream().map(Person::getEmailKey).toList()).stream()
                .collect(Collectors.toMap(SourceRecord::getNaturalKey, Function.identity()));
        return found.stream().collect(Collectors.toMap(Person::getId, person -> card(person, hrByKey.get(person.getEmailKey()))));
    }

    public PersonCard card(UUID personId) {
        return cards(List.of(personId)).getOrDefault(personId, new PersonCard(personId, null, null, 0, Map.of()));
    }

    private static PersonCard card(Person person, SourceRecord hr) {
        if (hr == null) {
            return new PersonCard(person.getId(), person.getEmailKey(), null, 0, Map.of());
        }
        return new PersonCard(person.getId(), person.getEmailKey(), hr.getId(), hr.getLastRowNumber(), hr.getValues());
    }
}
