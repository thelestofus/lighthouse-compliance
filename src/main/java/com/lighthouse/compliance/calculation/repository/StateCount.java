package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.PersonState;

public interface StateCount {

    PersonState getState();

    long getTotal();
}
