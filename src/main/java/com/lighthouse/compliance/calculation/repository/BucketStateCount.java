package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.PersonState;

public interface BucketStateCount {

    String getPrimaryBu();

    boolean getBuSupported();

    PersonState getState();

    long getTotal();
}
