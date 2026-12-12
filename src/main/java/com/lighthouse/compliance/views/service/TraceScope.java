package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ScopeType;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.Arrays;
import java.util.UUID;

public record TraceScope(ScopeType type, String key) {

    private static final String COMPANY_KEY = "ALL";

    public static TraceScope of(ScopeType type, String key) {
        ScopeType resolved = type == null ? ScopeType.COMPANY : type;
        if (resolved == ScopeType.PERSON) {
            throw ApiException.badRequest("Use personId to trace a person.");
        }
        if (resolved == ScopeType.COMPANY) {
            return new TraceScope(resolved, COMPANY_KEY);
        }
        if (key == null || key.isBlank()) {
            throw ApiException.badRequest("scopeKey is required for scopeType " + resolved + ".");
        }
        return new TraceScope(resolved, key.strip());
    }

    public static TraceScope ofPerson(UUID personId) {
        return new TraceScope(ScopeType.PERSON, personId.toString());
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

    public UUID personId() {
        return type == ScopeType.PERSON ? UUID.fromString(key) : null;
    }

    public String course() {
        return type == ScopeType.COURSE ? key : null;
    }
}
