package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class RequestKpis {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 6;

    private final List<RequestInput> created;
    private final Set<String> linkedRequestIds;

    RequestKpis(List<RequestInput> created, List<ResolvedActivity> activities) {
        this.created = created;
        this.linkedRequestIds = activities.stream()
                .map(ResolvedActivity::activity)
                .filter(activity -> activity.requestId() != null && (activity.completed() || activity.hasProgress()))
                .map(ActivityInput::requestId)
                .collect(Collectors.toSet());
    }

    List<KpiValue> values() {
        long requests = created.stream().map(RequestInput::requestId).distinct().count();
        Set<String> approved = created.stream().filter(RequestInput::approved).map(RequestInput::requestId).collect(Collectors.toSet());
        long implemented = approved.stream().filter(linkedRequestIds::contains).count();
        return List.of(
                new KpiValue(KpiNames.TRAINING_REQUESTS, Optional.of(BigDecimal.valueOf(requests)), Map.of()),
                new KpiValue(KpiNames.IMPLEMENTED_TRAININGS, Optional.of(BigDecimal.valueOf(implemented)), Map.of()),
                implementationRate(implemented, approved.size()));
    }

    private static KpiValue implementationRate(long implemented, long approved) {
        Optional<BigDecimal> rate = approved == 0 ? Optional.empty() : Optional.of(BigDecimal.valueOf(implemented).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(approved), SCALE, RoundingMode.HALF_UP));
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("numerator", implemented);
        detail.put("denominator", approved);
        return new KpiValue(KpiNames.IMPLEMENTATION_RATE, rate, detail);
    }
}
