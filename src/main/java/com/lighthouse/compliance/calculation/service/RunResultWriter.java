package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.CalculationResult;
import com.lighthouse.compliance.calculation.domain.EvaluatedObligation;
import com.lighthouse.compliance.calculation.domain.Finding;
import com.lighthouse.compliance.calculation.domain.Identity;
import com.lighthouse.compliance.calculation.domain.PersonOutcome;
import com.lighthouse.compliance.calculation.domain.Rate;
import com.lighthouse.compliance.calculation.domain.ScopedKpi;
import com.lighthouse.compliance.calculation.domain.SubjectType;
import com.lighthouse.compliance.calculation.entity.ActivityIdentity;
import com.lighthouse.compliance.calculation.entity.CalculationDiagnostic;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.calculation.entity.RateResult;
import com.lighthouse.compliance.calculation.repository.ActivityIdentityRepository;
import com.lighthouse.compliance.calculation.repository.CalculationDiagnosticRepository;
import com.lighthouse.compliance.calculation.repository.KpiResultRepository;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.calculation.repository.RateResultRepository;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RunResultWriter {

    private static final int CHUNK = 1000;

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final RateResultRepository rateResults;
    private final KpiResultRepository kpiResults;
    private final ActivityIdentityRepository activityIdentities;
    private final CalculationDiagnosticRepository diagnostics;
    private final JsonDocuments json;

    public void write(UUID runId, CalculationResult result, Map<String, UUID> personIds) {
        saveInChunks(personResults, result.people(), person -> personResult(runId, person, personIds));
        saveInChunks(obligationResults, result.obligations(), obligation -> obligationResult(runId, obligation, personIds));
        saveInChunks(rateResults, result.rates(), rate -> rateResult(runId, rate));
        saveInChunks(kpiResults, result.kpis(), kpi -> kpiResult(runId, kpi));
        saveInChunks(activityIdentities, result.activities(), resolved -> activityIdentity(runId, resolved.activity().id(),
                resolved.identity(), personIds));
        saveInChunks(diagnostics, result.findings(), finding -> diagnostic(runId, finding, personIds));
    }

    private static <S, T> void saveInChunks(JpaRepository<T, UUID> repository, List<S> items, Function<S, T> mapper) {
        for (int from = 0; from < items.size(); from += CHUNK) {
            repository.saveAllAndFlush(items.subList(from, Math.min(items.size(), from + CHUNK)).stream().map(mapper).toList());
        }
    }

    private static PersonResult personResult(UUID runId, PersonOutcome person, Map<String, UUID> personIds) {
        return PersonResult.builder()
                .runId(runId)
                .personId(personIds.get(person.profile().key()))
                .active(person.profile().active())
                .category(person.profile().category())
                .primaryBu(person.profile().primaryBu().isEmpty() ? null : person.profile().primaryBu())
                .buSupported(person.profile().buSupported())
                .piforGroup(person.piforGroup().orElse(null))
                .managerPersonId(person.managerKey().map(personIds::get).orElse(null))
                .state(person.state())
                .obligations(person.obligations())
                .nonCompliant(person.nonCompliant())
                .atRisk(person.atRisk())
                .compliantCount(person.compliant())
                .build();
    }

    private static ObligationResult obligationResult(UUID runId, EvaluatedObligation evaluated, Map<String, UUID> personIds) {
        return ObligationResult.builder()
                .runId(runId)
                .personId(personIds.get(evaluated.obligation().personKey()))
                .courseId(evaluated.obligation().courseId())
                .kind(evaluated.obligation().kind())
                .deadline(evaluated.obligation().deadline())
                .deadlineSource(evaluated.obligation().deadlineSource())
                .windowDays(evaluated.windowDays())
                .durationHours(evaluated.durationHours().orElse(null))
                .trainingStatus(evaluated.trainingStatus())
                .complianceStatus(evaluated.complianceStatus())
                .evidenceDate(evaluated.evidenceDate().orElse(null))
                .evidenceActivityId(evaluated.evidenceActivityId().orElse(null))
                .completedLate(evaluated.completedLate())
                .build();
    }

    private static RateResult rateResult(UUID runId, Rate rate) {
        return new RateResult(runId, rate.type(), rate.scopeType(), rate.scopeKey(), rate.numerator(), rate.denominator());
    }

    private KpiResult kpiResult(UUID runId, ScopedKpi scoped) {
        return new KpiResult(runId, scoped.kpi().name(), scoped.scopeType(), scoped.scopeKey(),
                scoped.kpi().value().orElse(null), json.write(scoped.kpi().detail()));
    }

    private static ActivityIdentity activityIdentity(UUID runId, UUID activityId, Identity identity, Map<String, UUID> personIds) {
        return new ActivityIdentity(runId, activityId, identity.personKey().map(personIds::get).orElse(null), identity.status());
    }

    private static CalculationDiagnostic diagnostic(UUID runId, Finding finding, Map<String, UUID> personIds) {
        String subject = finding.subjectType() == SubjectType.PERSON ? personIds.get(finding.subjectId()).toString()
                : finding.subjectId();
        return new CalculationDiagnostic(runId, finding.code(), finding.subjectType(), subject, finding.detail());
    }
}
