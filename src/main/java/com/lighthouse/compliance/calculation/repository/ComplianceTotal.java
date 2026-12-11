package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import java.math.BigDecimal;

public interface ComplianceTotal {

    ComplianceStatus getStatus();

    long getTotal();

    BigDecimal getHours();
}
