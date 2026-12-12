package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.BusinessUnits;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TrainingViews.PersonRow;

final class PersonRows {

    private PersonRows() {
    }

    static PersonRow of(PersonResult result, PersonCard card) {
        return new PersonRow(result.getPersonId(), card == null ? null : card.name(), card == null ? null : card.jobTitle(),
                BusinessUnits.bucket(result.isBuSupported(), result.getPrimaryBu()), result.getCategory(),
                StateLabels.of(result.getState()), result.getObligations(), result.getNonCompliant(), result.getAtRisk(),
                result.getCompliantCount());
    }
}
