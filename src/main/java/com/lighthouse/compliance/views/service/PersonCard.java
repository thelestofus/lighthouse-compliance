package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.HrColumns;
import com.lighthouse.compliance.calculation.domain.IsoDate;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public record PersonCard(UUID personId, String emailKey, UUID hrRecordId, int hrRow, Map<String, String> hr) {

    private static final String FULL_NAME = "Full Name";
    private static final String JOB_TITLE = "Job Title";
    private static final String TEAM = "Team";

    public String name() {
        return hr.get(FULL_NAME);
    }

    public String jobTitle() {
        return hr.get(JOB_TITLE);
    }

    public String team() {
        return hr.get(TEAM);
    }

    public String employeeType() {
        return hr.get(HrColumns.EMPLOYEE_TYPE);
    }

    public LocalDate entryDate() {
        return IsoDate.parse(hr.getOrDefault(HrColumns.ENTRY_DATE, "")).orElse(null);
    }
}
