package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonDetail;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonRow;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PeopleService {

    private final RunLocator runs;
    private final PersonResultRepository personResults;
    private final PersonDirectory people;
    private final PersonDetailQueries detailQueries;
    private final OperationLog operations;

    @Transactional(readOnly = true)
    public ImportViews.Page<PersonRow> people(UUID scenarioId, String businessUnit, PersonState state, String query, int page, int size) {
        Instant started = operations.start();
        CalculationRun run = run(scenarioId);
        Page<PersonResult> found = personResults.findPeople(run.getId(), blankToNull(businessUnit), null,
                null, state, likePattern(query), PageRequest.of(page, size));
        Map<UUID, PersonCard> cards = people.cards(found.stream().map(PersonResult::getPersonId).toList());
        List<PersonRow> rows = found.stream().map(result -> PersonRows.of(result, cards.get(result.getPersonId()))).toList();
        operations.success("people.list", run.getId(), rows.size(), started);
        return ImportViews.Page.of(rows, found.getNumber(), found.getSize(), found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PersonDetail person(UUID scenarioId, UUID personId) {
        Instant started = operations.start();
        CalculationRun run = run(scenarioId);
        PersonDetail person = detailQueries.person(run, personId);
        operations.success("people.person", run.getId(), person.detail().obligations().size(), started);
        return person;
    }

    private CalculationRun run(UUID scenarioId) {
        return scenarioId == null ? runs.baselineRun() : runs.currentRun(scenarioId);
    }

    private static String likePattern(String query) {
        String text = blankToNull(query);
        if (text == null) {
            return null;
        }
        String escaped = text.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped.replaceAll("\\s+", "%") + "%";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
