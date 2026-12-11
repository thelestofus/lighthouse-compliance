package com.lighthouse.compliance.calculation.repository;

import java.math.BigDecimal;

public interface BucketHours {

    String getPrimaryBu();

    boolean getBuSupported();

    BigDecimal getHours();
}
