package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record Rate(RateType type, ScopeType scopeType, String scopeKey, long numerator, long denominator) {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 6;

    public Optional<BigDecimal> percentage() {
        if (denominator == 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(numerator).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(denominator), SCALE, RoundingMode.HALF_UP));
    }

    public Map<String, Object> asDetail() {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("numerator", numerator);
        detail.put("denominator", denominator);
        detail.put("value", percentage().orElse(null));
        return detail;
    }
}
