package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.Arrays;

public record TraceScope(ScopeType type, String key) {

    private static final String COMPANY_KEY = "ALL";

    public static TraceScope of(ScopeType type, String key) {
        ScopeType resolved = type == null ? ScopeType.COMPANY : type;
        if (resolved == ScopeType.COMPANY) {
            return new TraceScope(resolved, COMPANY_KEY);
        }
        if (key == null || key.isBlank()) {
            throw ApiException.badRequest("scopeKey is required for scopeType " + resolved + ".");
        }
        return new TraceScope(resolved, key.strip());
    }

    public TraceScope requireOneOf(ScopeType... allowed) {
        if (!Arrays.asList(allowed).contains(type)) {
            throw ApiException.badRequest("scopeType " + type + " is not supported for this KPI.");
        }
        return this;
    }

    public String businessUnit() {
        return type == ScopeType.BU ? key : null;
    }

    public String category() {
        return type == ScopeType.CATEGORY ? key : null;
    }

    public String course() {
        return type == ScopeType.COURSE ? key : null;
    }
}
