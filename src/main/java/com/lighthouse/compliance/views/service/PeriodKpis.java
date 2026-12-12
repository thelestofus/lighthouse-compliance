package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.CalculationEngine;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.entity.Person;
import com.lighthouse.compliance.calculation.repository.PersonRepository;
import com.lighthouse.compliance.calculation.service.CalculationInputLoader;
import com.lighthouse.compliance.calculation.service.KpiResultMapper;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.web.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PeriodKpis {

    private final CalculationInputLoader inputs;
    private final KpiResultMapper mapper;
    private final PersonRepository people;
    private final JsonDocuments json;
    private final OperationLog operations;
    private final CalculationEngine engine = new CalculationEngine();

    public List<KpiResult> calculate(CalculationRun run, ReportingPeriod period) {
        Instant started = operations.start();
        List<KpiResult> kpis = results(run, parameters(run).withReportingPeriod(period.from(), period.to()), Optional.empty());
        operations.success("kpi.period", run.getId(), kpis.size(), started);
        return kpis;
    }

    public List<KpiResult> calculatePerson(CalculationRun run, Optional<ReportingPeriod> period, UUID personId) {
        Instant started = operations.start();
        String personKey = people.findById(personId).map(Person::getEmailKey).orElseThrow(() -> ApiException.notFound("Person not found."));
        ScenarioParameters parameters = period.map(requested -> parameters(run).withReportingPeriod(requested.from(), requested.to()))
                .orElseGet(() -> parameters(run));
        List<KpiResult> kpis = results(run, parameters, Optional.of(personKey)).stream()
                .filter(kpi -> kpi.getScopeType() == ScopeType.PERSON).toList();
        operations.success("kpi.person", run.getId(), kpis.size(), started);
        return kpis;
    }

    private ScenarioParameters parameters(CalculationRun run) {
        return json.read(run.getParameters(), ScenarioParameters.class);
    }

    private List<KpiResult> results(CalculationRun run, ScenarioParameters parameters, Optional<String> personKey) {
        return engine.calculate(inputs.load(), parameters, personKey).kpis().stream().map(kpi -> mapper.toResult(run.getId(), kpi)).toList();
    }
}
