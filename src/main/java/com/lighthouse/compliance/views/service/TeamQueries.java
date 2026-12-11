package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TeamViews.TeamData;
import com.lighthouse.compliance.views.dto.TeamViews.TeamRow;
import com.lighthouse.compliance.views.dto.TeamViews.TeamSummary;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class TeamQueries {

    static final int MAX_DIRECT_REPORTS = 500;

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final PersonDirectory people;

    @Transactional(readOnly = true)
    public TeamData team(CalculationRun run, UUID managerId) {
        Page<PersonResult> reports = personResults.findByRunIdAndManagerPersonIdAndActiveTrueOrderByPersonId(run.getId(), managerId,
                PageRequest.of(0, MAX_DIRECT_REPORTS));
        logWhenTruncated(run, reports);
        List<UUID> ids = reports.stream().map(PersonResult::getPersonId).toList();
        Map<UUID, PersonCard> cards = people.cards(Stream.concat(ids.stream(), Stream.of(managerId)).toList());
        Map<UUID, ObligationFigures> figures = figuresByPerson(run, ids);
        List<TeamRow> rows = reports.stream().map(report -> row(report, cards.get(report.getPersonId()), figures.get(report.getPersonId())))
                .sorted(Comparator.comparingInt(TeamRow::overdueCount).reversed().thenComparing(TeamRow::id)).toList();
        return new TeamData(managerName(cards, managerId), run.getReferenceDate(), summary(figures.values()), rows);
    }

    private static void logWhenTruncated(CalculationRun run, Page<PersonResult> reports) {
        if (reports.hasNext()) {
            log.atWarn()
                    .addKeyValue("operation", "team.view")
                    .addKeyValue("outcome", "truncated")
                    .addKeyValue("runId", run.getId())
                    .addKeyValue("count", reports.getTotalElements())
                    .log("team.truncated");
        }
    }

    private Map<UUID, ObligationFigures> figuresByPerson(CalculationRun run, List<UUID> ids) {
        Map<UUID, List<ObligationResult>> byPerson = obligationResults.findByRunIdAndPersonIdIn(run.getId(), ids).stream()
                .collect(Collectors.groupingBy(ObligationResult::getPersonId));
        return ids.stream().collect(Collectors.toMap(id -> id, id -> new ObligationFigures(byPerson.getOrDefault(id, List.of()))));
    }

    private static String managerName(Map<UUID, PersonCard> cards, UUID managerId) {
        PersonCard manager = cards.get(managerId);
        return manager == null ? null : manager.name();
    }

    private static TeamRow row(PersonResult report, PersonCard card, ObligationFigures figures) {
        PersonCard shown = card == null ? new PersonCard(report.getPersonId(), null, null, 0, Map.of()) : card;
        return new TeamRow(report.getPersonId(), shown.name(), shown.jobTitle(), report.getPrimaryBu(), shown.employeeType(),
                figures.overdue().size(), figures.overdueHours(), figures.overdueWithoutDuration(),
                figures.oldestOverdue().orElse(null), figures.nextDue().orElse(null), StateLabels.of(report.getState()));
    }

    private static TeamSummary summary(Collection<ObligationFigures> all) {
        BigDecimal hours = all.stream().map(ObligationFigures::overdueHours).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TeamSummary(hours, all.stream().mapToInt(ObligationFigures::overdueWithoutDuration).sum());
    }
}
