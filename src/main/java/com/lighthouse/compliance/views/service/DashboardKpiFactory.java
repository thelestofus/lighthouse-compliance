package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.KpiNames;
import com.lighthouse.compliance.calculation.entity.KpiResult;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.views.dto.TrainingViews.ComplianceHeadline;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardKpi;
import com.lighthouse.compliance.views.dto.TrainingViews.EvidenceRow;
import com.lighthouse.compliance.views.dto.TrainingViews.TrainingStatusCounts;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DashboardKpiFactory {

    public static final String EMPLOYEE_RATE = "EMPLOYEE_RATE";

    private static final String EMPLOYEE_RATE_KEY = "comp";
    private static final int COUNT_DIGITS = 0;
    private static final int HOURS_DIGITS = 4;
    private static final List<Spec> SPECS = List.of(
            new Spec(KpiNames.TRAINING_REQUESTS, "req", "count"),
            new Spec(KpiNames.IMPLEMENTED_TRAININGS, "impl", "count"),
            new Spec(KpiNames.IMPLEMENTATION_RATE, "rate", "percent"),
            new Spec(KpiNames.TOTAL_TRAINING_HOURS, "hours", "hours"),
            new Spec(KpiNames.AVERAGE_TRAINING_HOURS, "avg", "hours"),
            new Spec(KpiNames.DISTINCT_COURSES, "dist", "count"),
            new Spec(KpiNames.INDIVIDUAL_PARTICIPATIONS, "part", "count"),
            new Spec(KpiNames.TRAINING_STATUS, "status", "records"));

    private final JsonDocuments json;

    public List<DashboardKpi> kpis(List<KpiResult> stored, ComplianceHeadline headline) {
        Map<String, KpiResult> byName = stored.stream().collect(Collectors.toMap(KpiResult::getKpi, Function.identity()));
        List<DashboardKpi> kpis = new ArrayList<>(SPECS.stream().filter(spec -> byName.containsKey(spec.name()))
                .map(spec -> kpi(spec, byName.get(spec.name()))).toList());
        kpis.add(employeeRate(headline));
        return kpis;
    }

    public static String codeOf(String keyOrCode) {
        if (EMPLOYEE_RATE_KEY.equals(keyOrCode)) {
            return EMPLOYEE_RATE;
        }
        return SPECS.stream().filter(spec -> spec.key().equals(keyOrCode)).map(Spec::name).findFirst().orElse(keyOrCode);
    }

    public TrainingStatusCounts status(List<KpiResult> stored) {
        Map<String, Map<String, Object>> details = stored.stream()
                .collect(Collectors.toMap(KpiResult::getKpi, this::detail));
        Map<String, Object> status = details.getOrDefault(KpiNames.TRAINING_STATUS, Map.of());
        Map<String, Object> hours = details.getOrDefault(KpiNames.TOTAL_TRAINING_HOURS, Map.of());
        return new TrainingStatusCounts(count(status, "completed"), count(status, "inProgress"), count(status, "notStarted"),
                count(hours, "recordsWithoutHours"));
    }

    private DashboardKpi kpi(Spec spec, KpiResult result) {
        return new DashboardKpi(spec.key(), spec.name(), spec.unit(), result.getValue(), rows(spec.name(), detail(result)));
    }

    private static DashboardKpi employeeRate(ComplianceHeadline headline) {
        return new DashboardKpi(EMPLOYEE_RATE_KEY, EMPLOYEE_RATE, "percent", headline.rate(), List.of(
                row("Compliant", BigDecimal.valueOf(headline.compliant()), COUNT_DIGITS),
                row("At Risk", BigDecimal.valueOf(headline.atRisk()), COUNT_DIGITS),
                row("Non-Compliant", BigDecimal.valueOf(headline.nonCompliant()), COUNT_DIGITS),
                row("Unresolved", BigDecimal.valueOf(headline.unresolved()), COUNT_DIGITS)));
    }

    private static List<EvidenceRow> rows(String name, Map<String, Object> detail) {
        return switch (name) {
            case KpiNames.TOTAL_TRAINING_HOURS -> List.of(row("Records with missing hours", number(detail, "recordsWithoutHours"), COUNT_DIGITS));
            case KpiNames.AVERAGE_TRAINING_HOURS -> List.of(row("Total hours", number(detail, "totalHours"), HOURS_DIGITS),
                    row("Active people", number(detail, "activePeople"), COUNT_DIGITS));
            case KpiNames.IMPLEMENTATION_RATE -> List.of(row("Numerator", number(detail, "numerator"), COUNT_DIGITS),
                    row("Denominator", number(detail, "denominator"), COUNT_DIGITS));
            case KpiNames.TRAINING_STATUS -> List.of(row("Completed", number(detail, "completed"), COUNT_DIGITS),
                    row("In Progress", number(detail, "inProgress"), COUNT_DIGITS),
                    row("Not Started", number(detail, "notStarted"), COUNT_DIGITS));
            default -> List.of();
        };
    }

    private static EvidenceRow row(String label, BigDecimal value, int digits) {
        return new EvidenceRow(label, value, digits);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> detail(KpiResult result) {
        return json.read(result.getDetail(), Map.class);
    }

    private static long count(Map<String, Object> detail, String key) {
        return number(detail, key).longValue();
    }

    private static BigDecimal number(Map<String, Object> detail, String key) {
        Object value = detail.get(key);
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }

    private record Spec(String name, String key, String unit) {
    }
}
