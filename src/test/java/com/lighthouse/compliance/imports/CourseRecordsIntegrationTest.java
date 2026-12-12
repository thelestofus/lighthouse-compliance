package com.lighthouse.compliance.imports;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import org.junit.jupiter.api.Test;

class CourseRecordsIntegrationTest extends AbstractViewsIntegrationTest {

    private static final String RECORDS = "/api/compliance/courses/C1/records";

    @Test
    void reportsImportedEvidenceEvenBeforeCalculationAndRestrictsAccess() throws Exception {
        fetch(RECORDS, employee("ana")).andExpect(status().isForbidden());
        fetch(RECORDS).andExpect(status().isOk()).andExpect(jsonPath("$.activity").isEmpty());
        importDirectory();
        importAndWait(csv("pluralsight.csv", smallPluralsight()));
        importAndWait(csv("assignments.csv", Csv.withBom(DatasetHeaders.ASSIGNMENTS + "\r\nA1,ana@example.invalid,C1,Voluntary,2026-01-20,,\r\n")));
        recalculate();
        fetch(RECORDS).andExpect(status().isOk()).andExpect(jsonPath("$.obligations.total").value(6))
                .andExpect(jsonPath("$.obligations.completed").value(1))
                .andExpect(jsonPath("$.importedVoluntary").value(1))
                .andExpect(jsonPath("$.piforCodes[0]").value("P1"))
                .andExpect(jsonPath("$.activity[0].provider").value("SUPPLEMENTARY"))
                .andExpect(jsonPath("$.activity[0].records").value(2));
        mockMvc.perform(get(RECORDS).with(training()).param("provider", "Pluralsight").param("contentId", "P1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activity[0].provider").value("PLURALSIGHT"))
                .andExpect(jsonPath("$.activity[0].completed").value(1));
        mockMvc.perform(get(RECORDS).with(training()).param("provider", "LinkedIn").param("contentId", "P1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activity.length()").value(1))
                .andExpect(jsonPath("$.activity[0].provider").value("SUPPLEMENTARY"));
        fetch("/api/compliance/courses/other/records").andExpect(status().isOk())
                .andExpect(jsonPath("$.obligations.total").value(0))
                .andExpect(jsonPath("$.piforCodes").isEmpty()).andExpect(jsonPath("$.activity").isEmpty());
    }
}
