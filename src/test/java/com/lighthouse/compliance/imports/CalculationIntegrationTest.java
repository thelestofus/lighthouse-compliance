package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.25S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class CalculationIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SCENARIOS = "/api/compliance/scenarios";
    private static final String BASELINE = SCENARIOS + "/00000000-0000-0000-0000-000000000001";
    private static final String SIMULATION_PARAMETERS = "{\"referenceDate\":\"2026-01-01\",\"reportingStart\":\"2026-01-01\","
            + "\"reportingEnd\":\"2026-12-10\",\"shortCourseMaxHours\":20,\"trainingWarningDaysShort\":15,"
            + "\"trainingWarningDaysLong\":30,\"certificationWarningDays\":60,\"roleRegexMode\":\"CONTAINS\",\"currency\":\"EUR\"}";

    private String importSyntheticFiles() throws Exception {
        return importAndWait(SyntheticFiles.hr(), SyntheticFiles.structures(), SyntheticFiles.groups(), SyntheticFiles.mapping(),
                SyntheticFiles.catalogue(), SyntheticFiles.supplementary());
    }

    private Json recalculate(String scenarioPath) throws Exception {
        return json(mockMvc.perform(post(scenarioPath + "/recalculate").with(training())).andExpect(status().isOk()));
    }

    @Test
    void importRecalculatesTheBaselineAndCountsUnresolvedActivities() throws Exception {
        String batchId = importSyntheticFiles();

        Json baseline = getJson(BASELINE);
        Json batch = getJson(IMPORTS + "/" + batchId);

        assertThat(baseline.text("$.currentRun.status")).isEqualTo("COMPLETED");
        assertThat(baseline.integer("$.currentRun.population.people")).isEqualTo(2);
        assertThat(baseline.integer("$.currentRun.population.active")).isEqualTo(1);
        assertThat(batch.integer("$.totals.unmatched")).isEqualTo(1);
    }

    @Test
    void unmatchedRowsListTheActivityRowsThatMatchNobody() throws Exception {
        String batchId = importSyntheticFiles();

        Json page = getJson(IMPORTS + "/" + batchId + "/unmatched");

        assertThat(page.integer("$.totalItems")).isEqualTo(getJson(IMPORTS + "/" + batchId).integer("$.totals.unmatched"));
        assertThat(page.integer("$.totalItems")).isEqualTo(1);
        assertThat(page.text("$.items[0].fileName")).isEqualTo("supplementary.csv");
        assertThat(page.integer("$.items[0].rowNumber")).isEqualTo(3);
        assertThat(page.text("$.items[0].status")).isEqualTo("UNRESOLVED");
        assertThat(page.text("$.items[0].provider")).isEqualTo("SUPPLEMENTARY");
        assertThat(page.text("$.items[0].sourceEmail")).isEqualTo("ghost@example.invalid");
        assertThat(page.text("$.items[0].activityDate")).isEqualTo("2026-01-18");
        assertThat(page.text("$.items[0].observedHours")).isEqualTo("2.5");
    }

    @Test
    void unmatchedRowsNeedTheTrainingRoleAndAKnownBatch() throws Exception {
        String batchId = importSyntheticFiles();
        String path = IMPORTS + "/" + batchId + "/unmatched";

        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        fetch(path, asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE")).andExpect(status().isForbidden());
        fetch(path, asUser("finance-1", "fabio.finance", "ROLE_FINANCE")).andExpect(status().isForbidden());
        fetch(IMPORTS + "/00000000-0000-0000-0000-0000000000ff/unmatched").andExpect(status().isNotFound());
        fetch(path + "?size=201").andExpect(status().isBadRequest());
    }

    @Test
    void recalculateReturnsTheRunSummary() throws Exception {
        importSyntheticFiles();

        Json summary = recalculate(BASELINE);

        assertThat(summary.text("$.referenceDate")).isEqualTo("2026-12-10");
        assertThat(summary.integer("$.population.people")).isEqualTo(2);
        assertThat(summary.integer("$.population.active")).isEqualTo(1);
        assertThat(summary.integer("$.obligations.total")).isEqualTo(1);
        assertThat(summary.integer("$.obligations.byStatus.COMPLIANT")).isEqualTo(1);
        assertThat(summary.integer("$.people.byState.COMPLIANT")).isEqualTo(1);
        assertThat(summary.integer("$.rates.obligation.numerator")).isEqualTo(1);
        assertThat(summary.integer("$.rates.obligation.denominator")).isEqualTo(1);
    }

    @Test
    void simulationWithAnotherReferenceDateLeavesTheBaselineRunUntouched() throws Exception {
        importSyntheticFiles();
        String baselineRun = recalculate(BASELINE).text("$.runId");
        String simulationId = json(mockMvc.perform(post(SCENARIOS).with(training())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"What if\"}"))
                .andExpect(status().isCreated())).text("$.id");
        String simulationPath = SCENARIOS + "/" + simulationId;
        mockMvc.perform(put(simulationPath + "/parameters").with(training())
                .contentType(MediaType.APPLICATION_JSON).content(SIMULATION_PARAMETERS)).andExpect(status().isOk());

        Json simulation = recalculate(simulationPath);

        assertThat(simulation.text("$.referenceDate")).isEqualTo("2026-01-01");
        assertThat(simulation.integer("$.population.active")).isZero();
        assertThat(simulation.integer("$.obligations.total")).isZero();
        assertThat(getJson(BASELINE).text("$.currentRunId")).isEqualTo(baselineRun);
        assertThat(getJson(BASELINE).integer("$.currentRun.population.active")).isEqualTo(1);
    }

    @Test
    void baselineParametersCannotBeChanged() throws Exception {
        mockMvc.perform(put(BASELINE + "/parameters").with(training())
                .contentType(MediaType.APPLICATION_JSON).content(SIMULATION_PARAMETERS)).andExpect(status().isConflict());
    }

    @Test
    void nonTrainingRolesAreForbidden() throws Exception {
        mockMvc.perform(post(BASELINE + "/recalculate").with(asUser("hr-1", "hr.user", "ROLE_HR")))
                .andExpect(status().isForbidden());
        fetch(SCENARIOS, asUser("hr-1", "hr.user", "ROLE_HR")).andExpect(status().isForbidden());
    }
}
