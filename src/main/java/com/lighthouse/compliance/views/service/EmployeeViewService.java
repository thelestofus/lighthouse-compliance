package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.DeadlineSource;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.EmployeeViews.CompletedTraining;
import com.lighthouse.compliance.views.dto.EmployeeViews.DeadlineEvidence;
import com.lighthouse.compliance.views.dto.EmployeeViews.EmployeeHome;
import com.lighthouse.compliance.views.dto.EmployeeViews.EmployeeObligations;
import com.lighthouse.compliance.views.dto.EmployeeViews.Evidence;
import com.lighthouse.compliance.views.dto.EmployeeViews.NextCourse;
import com.lighthouse.compliance.views.dto.EmployeeViews.PersonContext;
import com.lighthouse.compliance.views.dto.EmployeeViews.StartCourse;
import com.lighthouse.compliance.views.dto.EmployeeViews.TodoTraining;
import com.lighthouse.compliance.views.dto.EmployeeViews.TrainingSummary;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeViewService {

    private static final int HOME_LIST_SIZE = 3;
    private static final Comparator<ObligationResult> BY_DEADLINE = Comparator.comparing(ObligationResult::getDeadline)
            .thenComparing(ObligationResult::getCourseId);

    private final RunLocator runs;
    private final CallerResolver callers;
    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final PersonDirectory people;
    private final CourseDirectory courses;
    private final Provenances provenances;
    private final OperationLog operations;

    @Transactional(readOnly = true)
    public EmployeeHome home() {
        Instant started = operations.start();
        CalculationRun run = runs.baselineRun();
        Caller caller = callers.resolve();
        PersonResult person = personResult(run, caller);
        ObligationFigures figures = figures(run, caller);
        Map<String, CourseCard> cards = courses.cards(courseIds(figures));
        EmployeeHome home = new EmployeeHome(run.getReferenceDate(), StateLabels.of(person.getState()), person.getNonCompliant(),
                start(figures, cards), next(figures, cards, run.getReferenceDate()), deadline(figures, caller),
                provenances.fileNameOf(DatasetType.TRAINING_CATALOGUE).orElse(null));
        operations.success("employee.home", run.getId(), figures.obligations().size(), started);
        return home;
    }

    @Transactional(readOnly = true)
    public EmployeeObligations obligations() {
        Instant started = operations.start();
        CalculationRun run = runs.baselineRun();
        Caller caller = callers.resolve();
        PersonResult person = personResult(run, caller);
        ObligationFigures figures = figures(run, caller);
        Map<String, CourseCard> cards = courses.cards(courseIds(figures));
        Map<UUID, List<ActivitySource>> activitySources = provenances.ofActivities(figures.completed().stream()
                .map(ObligationResult::getEvidenceActivityId).filter(id -> id != null).toList());
        Map<UUID, ActivitySource> catalogueSources = provenances.latestOfRecords(cards.values().stream().map(CourseCard::recordId).toList());
        EmployeeObligations view = new EmployeeObligations(context(run, caller, person), summary(figures, run.getReferenceDate()),
                figures.open().stream().sorted(BY_DEADLINE).map(obligation -> todo(obligation, cards.get(obligation.getCourseId()))).toList(),
                figures.completed().stream().sorted(Comparator.comparing(ObligationResult::getEvidenceDate,
                        Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(ObligationResult::getCourseId))
                        .map(obligation -> completed(obligation, cards.get(obligation.getCourseId()))).toList(),
                figures.obligations().stream().sorted(BY_DEADLINE).map(obligation -> evidence(obligation, run, activitySources,
                        catalogueSources, cards.get(obligation.getCourseId()))).toList());
        operations.success("employee.obligations", run.getId(), figures.obligations().size(), started);
        return view;
    }

    private PersonResult personResult(CalculationRun run, Caller caller) {
        return personResults.findByRunIdAndPersonId(run.getId(), caller.personId())
                .orElseThrow(() -> ApiException.notFound("No calculation result exists for the signed-in user."));
    }

    private ObligationFigures figures(CalculationRun run, Caller caller) {
        return new ObligationFigures(obligationResults.findByRunIdAndPersonId(run.getId(), caller.personId()));
    }

    private static List<String> courseIds(ObligationFigures figures) {
        return figures.obligations().stream().map(ObligationResult::getCourseId).distinct().toList();
    }

    private static List<StartCourse> start(ObligationFigures figures, Map<String, CourseCard> cards) {
        return figures.open().stream().filter(obligation -> obligation.getDurationHours() != null)
                .sorted(Comparator.comparing(ObligationResult::getDurationHours).thenComparing(ObligationResult::getCourseId))
                .limit(HOME_LIST_SIZE)
                .map(obligation -> {
                    CourseCard card = cards.get(obligation.getCourseId());
                    return new StartCourse(obligation.getCourseId(), title(card), obligation.getDurationHours(),
                            card == null ? null : card.catalogueRow());
                }).toList();
    }

    private static List<NextCourse> next(ObligationFigures figures, Map<String, CourseCard> cards, LocalDate referenceDate) {
        return figures.open().stream().sorted(BY_DEADLINE).limit(HOME_LIST_SIZE)
                .map(obligation -> new NextCourse(obligation.getCourseId(), title(cards.get(obligation.getCourseId())),
                        StateLabels.of(obligation.getTrainingStatus()), obligation.getDeadline(),
                        obligation.getDeadline().isBefore(referenceDate), StateLabels.of(obligation.getComplianceStatus())))
                .toList();
    }

    private DeadlineEvidence deadline(ObligationFigures figures, Caller caller) {
        Optional<ObligationResult> entryBased = figures.obligations().stream()
                .filter(obligation -> obligation.getDeadlineSource() == DeadlineSource.ENTRY_PLUS_DAYS).min(BY_DEADLINE);
        PersonCard card = people.card(caller.personId());
        return entryBased.map(obligation -> new DeadlineEvidence(card.entryDate(), obligation.getDeadline(),
                card.entryDate() == null ? null : (int) ChronoUnit.DAYS.between(card.entryDate(), obligation.getDeadline()),
                card.hrRecordId() == null ? null : card.hrRow(),
                provenances.fileNameOf(DatasetType.PIFOR_COURSE_MAPPING).orElse(null))).orElse(null);
    }

    private PersonContext context(CalculationRun run, Caller caller, PersonResult person) {
        String manager = person.getManagerPersonId() == null ? null : people.card(person.getManagerPersonId()).name();
        return new PersonContext(StateLabels.role(caller.user().role().name()), people.card(caller.personId()).name(), manager,
                run.getReferenceDate());
    }

    private static TrainingSummary summary(ObligationFigures figures, LocalDate referenceDate) {
        Integer dueSoonDays = figures.atRisk().stream().map(obligation -> (int) ChronoUnit.DAYS.between(referenceDate, obligation.getDeadline()))
                .min(Comparator.naturalOrder()).orElse(null);
        return new TrainingSummary(figures.completed().size(), figures.obligations().size(), figures.overdue().size(),
                figures.atRisk().size(), dueSoonDays);
    }

    private static TodoTraining todo(ObligationResult obligation, CourseCard card) {
        return new TodoTraining(obligation.getCourseId(), title(card), provider(card), StateLabels.of(obligation.getTrainingStatus()),
                obligation.getDeadline(), obligation.getDeadlineSource().name(), obligation.getWindowDays(),
                obligation.getDurationHours(), StateLabels.of(obligation.getComplianceStatus()), obligation.getId().toString());
    }

    private static CompletedTraining completed(ObligationResult obligation, CourseCard card) {
        return new CompletedTraining(obligation.getCourseId(), title(card), provider(card), obligation.getEvidenceDate(),
                obligation.getDeadline(), obligation.getDurationHours(), StateLabels.of(obligation.getTrainingStatus()),
                obligation.getId().toString());
    }

    private static Evidence evidence(ObligationResult obligation, CalculationRun run, Map<UUID, List<ActivitySource>> activitySources,
            Map<UUID, ActivitySource> catalogueSources, CourseCard card) {
        List<ActivitySource> activity = obligation.getEvidenceActivityId() == null ? List.of()
                : activitySources.getOrDefault(obligation.getEvidenceActivityId(), List.of());
        return new Evidence(obligation.getId().toString(), obligation.getCourseId(), run.getReferenceDate(), obligation.getDeadline(),
                obligation.getDeadlineSource().name(), obligation.getWindowDays(), obligation.getEvidenceDate(), activity,
                card == null ? null : catalogueSources.get(card.recordId()));
    }

    private static String title(CourseCard card) {
        return card == null ? null : card.title();
    }

    private static String provider(CourseCard card) {
        return card == null ? null : card.provider();
    }
}
