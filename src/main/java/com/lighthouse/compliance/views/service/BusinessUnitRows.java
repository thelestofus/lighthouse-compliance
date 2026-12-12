package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.BusinessUnits;
import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.domain.RateType;
import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.calculation.entity.RateResult;
import com.lighthouse.compliance.calculation.repository.BucketHours;
import com.lighthouse.compliance.calculation.repository.BucketStateCount;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.calculation.repository.PersonResultRepository;
import com.lighthouse.compliance.calculation.repository.RateResultRepository;
import com.lighthouse.compliance.views.domain.Percent;
import com.lighthouse.compliance.views.dto.TrainingViews.BusinessUnitRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BusinessUnitRows {

    private static final int HOURS_SCALE = 2;

    private final PersonResultRepository personResults;
    private final ObligationResultRepository obligationResults;
    private final RateResultRepository rateResults;

    public List<BusinessUnitRow> rows(UUID runId) {
        Map<String, Map<PersonState, Long>> peopleByBucket = new TreeMap<>();
        for (BucketStateCount count : personResults.countByBucketAndState(runId)) {
            peopleByBucket.computeIfAbsent(BusinessUnits.bucket(count.getBuSupported(), count.getPrimaryBu()),
                    bucket -> new EnumMap<>(PersonState.class)).merge(count.getState(), count.getTotal(), Long::sum);
        }
        Map<String, BigDecimal> hoursByBucket = obligationResults.hoursByBucket(runId, ComplianceStatus.NON_COMPLIANT).stream()
                .collect(Collectors.toMap(hours -> BusinessUnits.bucket(hours.getBuSupported(), hours.getPrimaryBu()),
                        BucketHours::getHours, BigDecimal::add));
        Map<String, RateResult> ratesByBucket = rateResults.findByRunIdAndRate(runId, RateType.EMPLOYEE).stream()
                .filter(rate -> rate.getScopeType() == ScopeType.BU)
                .collect(Collectors.toMap(RateResult::getScopeKey, rate -> rate));
        return peopleByBucket.entrySet().stream()
                .map(entry -> row(entry.getKey(), entry.getValue(), ratesByBucket.get(entry.getKey()),
                        hoursByBucket.getOrDefault(entry.getKey(), BigDecimal.ZERO)))
                .toList();
    }

    private static BusinessUnitRow row(String bucket, Map<PersonState, Long> counts, RateResult rate, BigDecimal hours) {
        long nonCompliant = counts.getOrDefault(PersonState.NON_COMPLIANT, 0L);
        long conforming = rate == null ? 0 : rate.getNumerator();
        long determinable = rate == null ? 0 : rate.getDenominator();
        BigDecimal perPerson = nonCompliant == 0 ? null
                : hours.divide(BigDecimal.valueOf(nonCompliant), HOURS_SCALE, RoundingMode.HALF_UP);
        return new BusinessUnitRow(bucket, bucket, counts.values().stream().mapToLong(Long::longValue).sum(),
                Percent.of(conforming, determinable), conforming, determinable, hours, perPerson);
    }
}
