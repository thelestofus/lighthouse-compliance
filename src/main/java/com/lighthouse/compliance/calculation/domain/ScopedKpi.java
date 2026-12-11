package com.lighthouse.compliance.calculation.domain;

public record ScopedKpi(ScopeType scopeType, String scopeKey, KpiValue kpi) {
}
