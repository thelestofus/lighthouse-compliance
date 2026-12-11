package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

public record KpiValue(String name, Optional<BigDecimal> value, Map<String, Object> detail) {
}
