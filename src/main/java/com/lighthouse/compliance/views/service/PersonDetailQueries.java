package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TeamViews.DueSoon;
import com.lighthouse.compliance.views.dto.TeamViews.Headline;
import com.lighthouse.compliance.views.dto.TeamViews.Obligation;
import com.lighthouse.compliance.views.dto.TeamViews.PersonDetailRecord;
import com.lighthouse.compliance.views.dto.TeamViews.Profile;
import com.lighthouse.compliance.views.dto.TeamViews.RecoveryStep;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonDetail;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PersonDetailQueries {

    private static final int SHORTEST_COUNT = 3;
    private static final Comparator<ObligationResult> SHORTEST_FIRST = Comparator
            .comparing(ObligationResult::getDurationHours, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(ObligationResult::getDeadline).thenComparing(ObligationResult::getCourseId);

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final PersonDirectory people;
    private final CourseDirectory courses;

    @Transactional(readOnly = true)
    public PersonDetailRecord detail(CalculationRun run, UUID managerId, UUID personId) {
        PersonResult report = activeResult(run, personId).filter(result -> managerId.equals(result.getManagerPersonId()))
                .orElseThrow(PersonDetailQueries::notFound);
        return detail(run, report, people.card(personId));
    }

    @Transactional(readOnly = true)
    public PersonDetail person(CalculationRun run, UUID personId) {
        PersonResult result = activeResult(run, personId).orElseThrow(PersonDetailQueries::notFound);
        PersonCard card = people.card(personId);
        return new PersonDetail(PersonRows.of(result, card), run.getReferenceDate(), detail(run, result, card));
    }

    private Optional<PersonResult> activeResult(CalculationRun run, UUID personId) {
        return personResults.findByRunIdAndPersonId(run.getId(), personId).filter(PersonResult::isActive);
    }

    private static ApiException notFound() {
        return ApiException.notFound("Person not found.");
    }

    private PersonDetailRecord detail(CalculationRun run, PersonResult result, PersonCard card) {
        UUID personId = result.getPersonId();
        ObligationFigures figures = new ObligationFigures(obligationResults.findByRunIdAndPersonId(run.getId(), personId));
        Map<String, CourseCard> cards = courses.cards(figures.obligations().stream().map(ObligationResult::getCourseId).distinct().toList());
        return new PersonDetailRecord(personId, new Profile(card.team(), card.entryDate(), managerName(result)),
                headline(figures, run.getReferenceDate()), recoveryPlan(figures, cards), obligations(figures, cards, run.getReferenceDate()));
    }

    private String managerName(PersonResult result) {
        UUID managerId = result.getManagerPersonId();
        return managerId == null ? null : people.card(managerId).name();
    }

    private static Headline headline(ObligationFigures figures, LocalDate referenceDate) {
        List<ObligationResult> shortest = shortestOverdue(figures);
        Integer inDays = figures.atRisk().stream().map(obligation -> daysUntil(obligation, referenceDate)).min(Comparator.naturalOrder())
                .orElse(null);
        return new Headline(figures.overdue().size(), new DueSoon(figures.atRisk().size(), inDays), shortest.size(),
                shortest.stream().map(ObligationResult::getDurationHours).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static List<ObligationResult> shortestOverdue(ObligationFigures figures) {
        return figures.overdue().stream().filter(obligation -> obligation.getDurationHours() != null).sorted(SHORTEST_FIRST)
                .limit(SHORTEST_COUNT).toList();
    }

    private static List<RecoveryStep> recoveryPlan(ObligationFigures figures, Map<String, CourseCard> cards) {
        List<ObligationResult> shortest = shortestOverdue(figures);
        List<ObligationResult> rest = new ArrayList<>(figures.overdue().stream().sorted(SHORTEST_FIRST).toList());
        rest.removeAll(shortest);
        List<RecoveryStep> plan = new ArrayList<>();
        for (int index = 0; index < shortest.size(); index++) {
            plan.add(step(index + 1, shortest.get(index), cards));
        }
        rest.forEach(obligation -> plan.add(step(null, obligation, cards)));
        return plan;
    }

    private static RecoveryStep step(Integer rank, ObligationResult obligation, Map<String, CourseCard> cards) {
        CourseCard card = cards.get(obligation.getCourseId());
        return new RecoveryStep(rank, obligation.getCourseId(), card == null ? null : card.title(),
                card == null ? null : card.provider(), obligation.getDeadline(), obligation.getDurationHours());
    }

    private static List<Obligation> obligations(ObligationFigures figures, Map<String, CourseCard> cards, LocalDate referenceDate) {
        return figures.obligations().stream()
                .sorted(Comparator.comparing(ObligationResult::getDeadline).thenComparing(ObligationResult::getCourseId))
                .map(obligation -> obligation(obligation, cards.get(obligation.getCourseId()), referenceDate)).toList();
    }

    private static Obligation obligation(ObligationResult obligation, CourseCard card, LocalDate referenceDate) {
        boolean open = obligation.getEvidenceDate() == null && !obligation.getDeadline().isBefore(referenceDate);
        return new Obligation(obligation.getId(), obligation.getCourseId(), card == null ? null : card.title(),
                obligation.getKind().name(), card == null ? null : card.provider(), obligation.getDurationHours(),
                obligation.getDeadline(), obligation.getEvidenceDate(), open ? daysUntil(obligation, referenceDate) : null,
                obligation.getDeadlineSource().name(), obligation.getWindowDays(), StateLabels.of(obligation.getComplianceStatus()));
    }

    private static int daysUntil(ObligationResult obligation, LocalDate referenceDate) {
        return (int) ChronoUnit.DAYS.between(referenceDate, obligation.getDeadline());
    }
}
