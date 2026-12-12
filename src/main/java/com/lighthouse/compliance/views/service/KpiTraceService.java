package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.KpiNames;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.Percent;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TrainingViews.KpiTrace;
import com.lighthouse.compliance.views.service.TraceRates.Ratio;
import com.lighthouse.compliance.views.dto.TrainingViews.TraceRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class KpiTraceService {

    public static final String TRAINING_RATE = "TRAINING_RATE";

    private static final List<PersonState> APPLICABLE_STATES = List.of(PersonState.NON_COMPLIANT, PersonState.AT_RISK,
            PersonState.COMPLIANT);

    private final RunLocator runs;
    private final ObligationResultRepository obligationResults;
    private final PersonResultRepository personResults;
    private final TraceRates rates;
    private final PersonDirectory people;
    private final Provenances provenances;
    private final ActivityTraces activityTraces;
    private final OperationLog operations;

    @Transactional(readOnly = true)
    public KpiTrace trace(String keyOrCode, UUID scenarioId, TraceScope scope, Optional<ReportingPeriod> period, Pageable pageable) {
        Instant started = operations.start();
        String kpi = DashboardKpiFactory.codeOf(keyOrCode);
        CalculationRun run = scenarioId == null ? runs.baselineRun() : runs.currentRun(scenarioId);
        period.ifPresent(requested -> requested.requireNotAfter(run.getReferenceDate()));
        requirePersonInRun(run, scope);
        KpiTrace trace = switch (kpi) {
            case KpiNames.COMPLIANCE_RATE -> obligationTrace(run, kpi, RateType.OBLIGATION, companyBuOrCategory(scope), pageable);
            case TRAINING_RATE -> obligationTrace(run, kpi, RateType.TRAINING, scope.requireOneOf(ScopeType.COURSE), pageable);
            case DashboardKpiFactory.EMPLOYEE_RATE -> employeeTrace(run, kpi, companyBuOrCategory(scope), pageable);
            case KpiNames.TRAINING_STATUS, KpiNames.TOTAL_TRAINING_HOURS, KpiNames.AVERAGE_TRAINING_HOURS, KpiNames.DISTINCT_COURSES,
                    KpiNames.INDIVIDUAL_PARTICIPATIONS -> activityTraces.trace(run, kpi, companyBuOrCategory(scope), period, pageable);
            default -> throw ApiException.notFound("KPI not found.");
        };
        operations.success("kpi.trace", run.getId(), trace.records().items().size(), started);
        return trace;
    }

    private void requirePersonInRun(CalculationRun run, TraceScope scope) {
        if (scope.type() == ScopeType.PERSON && personResults.findByRunIdAndPersonId(run.getId(), scope.personId()).isEmpty()) {
            throw ApiException.notFound("Person not found.");
        }
    }

    private static TraceScope companyBuOrCategory(TraceScope scope) {
        return scope.requireOneOf(ScopeType.COMPANY, ScopeType.BU, ScopeType.CATEGORY, ScopeType.PERSON);
    }

    private KpiTrace obligationTrace(CalculationRun run, String kpi, RateType rateType, TraceScope scope, Pageable pageable) {
        Ratio rate = rates.of(run, rateType, scope);
        Page<ObligationResult> found = obligationResults.findInScope(run.getId(), scope.businessUnit(), scope.category(), scope.personId(),
                scope.course(), pageable);
        Map<UUID, List<ActivitySource>> sources = provenances.ofActivities(found.stream()
                .map(ObligationResult::getEvidenceActivityId).filter(id -> id != null).toList());
        List<TraceRecord> records = found.stream().map(obligation -> new TraceRecord("OBLIGATION", obligation.getId(),
                obligation.getPersonId(), obligation.getCourseId(), StateLabels.of(obligation.getComplianceStatus()),
                obligation.getComplianceStatus() != ComplianceStatus.NON_COMPLIANT, obligation.getDurationHours(),
                obligation.getDeadline(), sourcesOf(sources, obligation.getEvidenceActivityId()))).toList();
        return rateTrace(run, kpi, scope, rate, found, records);
    }

    private KpiTrace employeeTrace(CalculationRun run, String kpi, TraceScope scope, Pageable pageable) {
        Ratio rate = rates.of(run, RateType.EMPLOYEE, scope);
        Page<PersonResult> found = personResults.findInScopeWithStates(run.getId(), scope.businessUnit(), scope.category(), scope.personId(),
                APPLICABLE_STATES, pageable);
        Map<UUID, PersonCard> cards = people.cards(found.stream().map(PersonResult::getPersonId).toList());
        Map<UUID, ActivitySource> hrSources = provenances.latestOfRecords(cards.values().stream()
                .map(PersonCard::hrRecordId).filter(id -> id != null).toList());
        List<TraceRecord> records = found.stream().map(person -> new TraceRecord("PERSON", person.getId(), person.getPersonId(), null,
                StateLabels.of(person.getState()), person.getState() != PersonState.NON_COMPLIANT, null, null,
                hrSource(cards.get(person.getPersonId()), hrSources))).toList();
        return rateTrace(run, kpi, scope, rate, found, records);
    }

    private static KpiTrace rateTrace(CalculationRun run, String kpi, TraceScope scope, Ratio rate, Page<?> found,
            List<TraceRecord> records) {
        BigDecimal value = Percent.of(rate.numerator(), rate.denominator());
        return new KpiTrace(kpi, scope.type().name(), scope.key(), run.getId(), value, rate.numerator(), rate.denominator(),
                page(found, records));
    }

    static ImportViews.Page<TraceRecord> page(Page<?> found, List<TraceRecord> records) {
        return ImportViews.Page.of(records, found.getNumber(), found.getSize(), found.getTotalElements());
    }

    static List<ActivitySource> sourcesOf(Map<UUID, List<ActivitySource>> sources, UUID ownerId) {
        return ownerId == null ? List.of() : sources.getOrDefault(ownerId, List.of());
    }

    private static List<ActivitySource> hrSource(PersonCard card, Map<UUID, ActivitySource> hrSources) {
        ActivitySource source = card == null || card.hrRecordId() == null ? null : hrSources.get(card.hrRecordId());
        return source == null ? List.of() : List.of(source);
    }
}
