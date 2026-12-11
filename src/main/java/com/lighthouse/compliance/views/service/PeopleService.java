package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.BusinessUnits;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.views.domain.StateLabels;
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
    private final OperationLog operations;

    @Transactional(readOnly = true)
    public ImportViews.Page<PersonRow> people(UUID scenarioId, String businessUnit, PersonState state, String query, int page, int size) {
        Instant started = operations.start();
        CalculationRun run = scenarioId == null ? runs.baselineRun() : runs.currentRun(scenarioId);
        Page<PersonResult> found = personResults.findPeople(run.getId(), blankToNull(businessUnit), null,
                null, state, likePattern(query), PageRequest.of(page, size));
        Map<UUID, PersonCard> cards = people.cards(found.stream().map(PersonResult::getPersonId).toList());
        List<PersonRow> rows = found.stream().map(result -> row(result, cards.get(result.getPersonId()))).toList();
        operations.success("people.list", run.getId(), rows.size(), started);
        return ImportViews.Page.of(rows, found.getNumber(), found.getSize(), found.getTotalElements());
    }

    private static PersonRow row(PersonResult result, PersonCard card) {
        return new PersonRow(result.getPersonId(), card == null ? null : card.name(), card == null ? null : card.jobTitle(),
                BusinessUnits.bucket(result.isBuSupported(), result.getPrimaryBu()), result.getCategory(),
                StateLabels.of(result.getState()), result.getObligations(), result.getNonCompliant(), result.getAtRisk(),
                result.getCompliantCount());
    }

    private static String likePattern(String query) {
        String text = blankToNull(query);
        if (text == null) {
            return null;
        }
        String escaped = text.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
