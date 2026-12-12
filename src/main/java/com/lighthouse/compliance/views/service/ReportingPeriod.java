package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.platform.web.ApiException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public record ReportingPeriod(LocalDate from, LocalDate to) {

    private static final long MAX_DAYS = 1826;

    public static Optional<ReportingPeriod> of(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return Optional.empty();
        }
        if (from == null || to == null) {
            throw ApiException.badRequest("from and to must be provided together.");
        }
        if (from.isAfter(to)) {
            throw ApiException.badRequest("from must not be after to.");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS) {
            throw ApiException.badRequest("The period must not be longer than " + MAX_DAYS + " days.");
        }
        return Optional.of(new ReportingPeriod(from, to));
    }

    public void requireNotAfter(LocalDate referenceDate) {
        if (to.isAfter(referenceDate)) {
            throw ApiException.badRequest("to must not be after the reference date " + referenceDate + ".");
        }
    }

    public String cacheScope() {
        return "period=" + from + ".." + to;
    }
}
