package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ScopedKpi;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KpiResultMapper {

    private final JsonDocuments json;

    public KpiResult toResult(UUID runId, ScopedKpi scoped) {
        return new KpiResult(runId, scoped.kpi().name(), scoped.scopeType(), scoped.scopeKey(),
                scoped.kpi().value().orElse(null), json.write(scoped.kpi().detail()));
    }
}
