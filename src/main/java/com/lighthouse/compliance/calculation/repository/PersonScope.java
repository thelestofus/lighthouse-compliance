package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.BusinessUnits;

final class PersonScope {

    static final String BUCKET = "case when p.buSupported = true then p.primaryBu else '" + BusinessUnits.UNKNOWN + "' end";

    static final String FILTER = "p.runId = :runId and p.active = true"
            + " and (:bu is null or " + BUCKET + " = :bu)"
            + " and (:category is null or p.category = :category)"
            + " and (:personId is null or p.personId = :personId)";

    private PersonScope() {
    }
}
