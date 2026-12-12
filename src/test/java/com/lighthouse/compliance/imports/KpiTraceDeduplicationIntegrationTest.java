package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.Xlsx;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.33S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class KpiTraceDeduplicationIntegrationTest extends AbstractViewsIntegrationTest {

    private static final int PEOPLE_IN_FIXTURE = 6;

    @BeforeEach
    void importDirectoryWithTwoCodesForTheSameCourse() throws Exception {
        MockMultipartFile twoCodes = csv("groups.xlsx", Xlsx.workbook("IFCAM_PIFOR_List", List.of(
                DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS), List.<Object>of("KLx_Int", "Operational CACIB", "P1|P2"))));
        MockMultipartFile duplicatedMapping = csv("mapping.csv",
                Csv.withBom(DatasetHeaders.PIFOR_MAPPING + "\r\nP1,C1,PC1,30,\r\nP2,C1,PC1,30,\r\n"));
        importAndWait(hr(), structures(), twoCodes, duplicatedMapping, catalogue(),
                supplementary("supplementary.csv", completion("A1", "ana"), completion("A2", "ghost")));
    }

    private List<Json> pages(String kpi) throws Exception {
        List<Json> pages = new ArrayList<>();
        Json page = json(fetch(KPIS + "/" + kpi + "/trace?size=2").andExpect(status().isOk()));
        pages.add(page);
        for (int number = 1; number < page.integer("$.records.totalPages"); number++) {
            pages.add(json(fetch(KPIS + "/" + kpi + "/trace?size=2&page=" + number).andExpect(status().isOk())));
        }
        return pages;
    }

    private void assertTraceMatchesTheRate(String kpi) throws Exception {
        List<Json> pages = pages(kpi);
        List<String> ids = pages.stream().flatMap(page -> page.texts("$.records.items[*].id").stream()).toList();
        long inNumerator = pages.stream().mapToLong(page -> page.size("$.records.items[?(@.inNumerator==true)]")).sum();

        assertThat(pages.getFirst().integer("$.denominator")).isEqualTo(PEOPLE_IN_FIXTURE);
        assertThat(pages.getFirst().integer("$.numerator")).isEqualTo(1);
        assertThat(pages.getFirst().integer("$.records.totalItems")).isEqualTo(PEOPLE_IN_FIXTURE);
        assertThat(ids).hasSize(PEOPLE_IN_FIXTURE).doesNotHaveDuplicates();
        assertThat(inNumerator).isEqualTo(pages.getFirst().integer("$.numerator"));
    }

    @Test
    void complianceRateTraceHasOneRecordPerPersonAndCourseDespiteTwoMappedCodes() throws Exception {
        assertTraceMatchesTheRate("COMPLIANCE_RATE");
    }

    @Test
    void employeeRateTraceHasOneRecordPerApplicablePerson() throws Exception {
        assertTraceMatchesTheRate("EMPLOYEE_RATE");
    }
}
