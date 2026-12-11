package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class ActivityKpis {

    private static final int AVERAGE_SCALE = 10;

    private final CourseCatalog catalog;
    private final List<ResolvedActivity> records;
    private final long activePeople;

    ActivityKpis(CourseCatalog catalog, List<ResolvedActivity> records, long activePeople) {
        this.catalog = catalog;
        this.records = records;
        this.activePeople = activePeople;
    }

    List<KpiValue> values() {
        return List.of(trainingStatus(), totalHours(), averageHours(), distinctCourses(), participations());
    }

    private KpiValue trainingStatus() {
        long completed = records.stream().filter(record -> record.activity().completed()).count();
        long inProgress = records.stream().filter(record -> !record.activity().completed() && record.activity().hasProgress()).count();
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("completed", completed);
        detail.put("inProgress", inProgress);
        detail.put("notStarted", records.size() - completed - inProgress);
        return new KpiValue(KpiNames.TRAINING_STATUS, Optional.of(BigDecimal.valueOf(records.size())), detail);
    }

    private KpiValue totalHours() {
        long withoutHours = records.stream().filter(record -> record.activity().observedHours() == null).count();
        return new KpiValue(KpiNames.TOTAL_TRAINING_HOURS, Optional.of(sumHours()), Map.of("recordsWithoutHours", withoutHours));
    }

    private KpiValue averageHours() {
        BigDecimal total = sumHours();
        Optional<BigDecimal> average = activePeople == 0 ? Optional.empty()
                : Optional.of(total.divide(BigDecimal.valueOf(activePeople), AVERAGE_SCALE, RoundingMode.HALF_UP));
        return new KpiValue(KpiNames.AVERAGE_TRAINING_HOURS, average, Map.of("totalHours", total, "activePeople", activePeople));
    }

    private KpiValue distinctCourses() {
        Set<String> courses = records.stream().map(this::courseKey).collect(Collectors.toSet());
        return new KpiValue(KpiNames.DISTINCT_COURSES, Optional.of(BigDecimal.valueOf(courses.size())), Map.of());
    }

    private KpiValue participations() {
        Set<String> participations = records.stream()
                .map(record -> record.identity().personKey().orElseThrow() + "|" + courseKey(record))
                .collect(Collectors.toSet());
        return new KpiValue(KpiNames.INDIVIDUAL_PARTICIPATIONS, Optional.of(BigDecimal.valueOf(participations.size())), Map.of());
    }

    private BigDecimal sumHours() {
        return records.stream().map(record -> record.activity().observedHours()).filter(hours -> hours != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String courseKey(ResolvedActivity record) {
        ActivityInput activity = record.activity();
        return catalog.courseOf(activity).orElseGet(() -> activity.provider() + "|" + activity.contentId());
    }
}
