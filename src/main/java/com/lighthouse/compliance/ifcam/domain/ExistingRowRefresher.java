package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.PersonProfile;

final class ExistingRowRefresher {

    private final HrDirectoryValues hr;

    ExistingRowRefresher(HrDirectoryValues hr) {
        this.hr = hr;
    }

    DirectoryRow refresh(DirectoryRow previous, PersonProfile person) {
        return previous
                .withIfPresent(DirectoryColumns.LOGIN, hr.email(person))
                .withIfPresent(DirectoryColumns.MAIL, hr.email(person))
                .withIfPresent(DirectoryColumns.FIRST_NAME, hr.firstName(person))
                .withIfPresent(DirectoryColumns.LAST_NAME, hr.lastName(person))
                .withIfPresent(DirectoryColumns.CODE, hr.code(person))
                .withIfPresent(DirectoryColumns.POSITION_TITLE, hr.positionTitle(person))
                .withIfPresent(DirectoryColumns.JOB_STARTED_ON, hr.jobStartedOn(person))
                .withIfPresent(DirectoryColumns.CATEGORY, person.category())
                .withIfPresent(DirectoryColumns.STRUCTURE, hr.structure(person))
                .withIfPresent(DirectoryColumns.PIFOR_CODES, hr.piforCodes(person));
    }
}
