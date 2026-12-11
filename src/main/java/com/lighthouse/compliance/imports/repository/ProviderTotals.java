package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.math.BigDecimal;

public interface ProviderTotals {

    ActivityProvider getProvider();

    long getActivities();

    long getCompleted();

    long getPeople();

    BigDecimal getObservedHours();

    long getActivitiesWithoutHours();
}
