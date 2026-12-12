package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.CalculationEngine;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.calculation.service.CalculationInputLoader;
import com.lighthouse.compliance.calculation.service.KpiResultMapper;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PeriodKpis {

    private final CalculationInputLoader inputs;
    private final KpiResultMapper mapper;
    private final JsonDocuments json;
    private final OperationLog operations;
    private final CalculationEngine engine = new CalculationEngine();

    public List<KpiResult> calculate(CalculationRun run, ReportingPeriod period) {
        Instant started = operations.start();
        ScenarioParameters parameters = json.read(run.getParameters(), ScenarioParameters.class)
                .withReportingPeriod(period.from(), period.to());
        List<KpiResult> kpis = engine.calculate(inputs.load(), parameters).kpis().stream()
                .map(kpi -> mapper.toResult(run.getId(), kpi)).toList();
        operations.success("kpi.period", run.getId(), kpis.size(), started);
        return kpis;
    }
}
