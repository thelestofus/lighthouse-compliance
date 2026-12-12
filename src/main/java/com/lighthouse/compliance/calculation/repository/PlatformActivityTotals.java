package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface PlatformActivityTotals {

    ActivityProvider getProvider();

    long getRecords();

    LocalDate getLastActivityOn();

    BigDecimal getHours();
}
