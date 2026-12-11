package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.HrColumns;
import com.lighthouse.compliance.calculation.domain.PersonOutcome;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PeopleUpdatedPublisher {

    private static final String EVENT_TYPE = "compliance.people.updated";

    private final EventPublisher events;

    void publish(UUID runId, LocalDate referenceDate, List<PersonOutcome> people, Map<String, UUID> personIds) {
        events.publish(EVENT_TYPE, new Payload(runId, referenceDate, people.stream().map(person -> member(person, personIds)).toList()));
    }

    private static Member member(PersonOutcome person, Map<String, UUID> personIds) {
        return new Member(personIds.get(person.profile().key()), person.profile().key(), person.profile().field(HrColumns.FULL_NAME),
                person.profile().active(), person.profile().category(), person.profile().primaryBu(),
                person.managerKey().map(personIds::get).orElse(null));
    }

    private record Payload(UUID runId, LocalDate referenceDate, List<Member> people) {
    }

    private record Member(UUID personId, String emailKey, String displayName, boolean active, String category, String primaryBu,
            UUID managerPersonId) {
    }
}
