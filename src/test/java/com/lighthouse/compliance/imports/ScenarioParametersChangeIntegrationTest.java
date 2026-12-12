package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.25S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ScenarioParametersChangeIntegrationTest extends AbstractViewsIntegrationTest {

    private static final String SCENARIOS = "/api/compliance/scenarios";
    private static final String BASELINE = SCENARIOS + "/00000000-0000-0000-0000-000000000001";
    private static final String TRAINER = "pedro.almeida.training";
    private static final String NARROW_WINDOWS = parameters("2026-01-20", 5, 5);
    private static final String WIDE_WINDOWS = parameters("2026-01-25", 40, 40);
    private static final String WIDE_SAME_DATE = parameters("2026-01-20", 40, 40);

    private static String parameters(String referenceDate, int warningDaysShort, int warningDaysLong) {
        return "{\"referenceDate\":\"" + referenceDate + "\",\"reportingStart\":\"2026-01-01\",\"reportingEnd\":\"2026-12-10\","
                + "\"shortCourseMaxHours\":20,\"trainingWarningDaysShort\":" + warningDaysShort
                + ",\"trainingWarningDaysLong\":" + warningDaysLong
                + ",\"certificationWarningDays\":60,\"roleRegexMode\":\"CONTAINS\",\"currency\":\"EUR\"}";
    }

    private String createSimulation(String name) throws Exception {
        return json(mockMvc.perform(post(SCENARIOS).with(training()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}")).andExpect(status().isCreated())).text("$.id");
    }

    private Json changeParameters(String scenarioId, String body) throws Exception {
        return json(mockMvc.perform(put(SCENARIOS + "/" + scenarioId + "/parameters").with(training())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()));
    }

    private Json recalculateScenario(String scenarioId) throws Exception {
        return json(mockMvc.perform(post(SCENARIOS + "/" + scenarioId + "/recalculate").with(training()))
                .andExpect(status().isOk()));
    }

    private Json resetScenario(String scenarioId) throws Exception {
        return json(mockMvc.perform(post(SCENARIOS + "/" + scenarioId + "/reset").with(training())).andExpect(status().isOk()));
    }

    private Json getWithScenario(String path, String scenarioId) throws Exception {
        return json(mockMvc.perform(get(path).with(training()).param("scenarioId", scenarioId).param("size", "100"))
                .andExpect(status().isOk()));
    }

    private int atRiskObligations(String scenarioId) {
        Integer total = jdbc.queryForObject("""
                SELECT count(*) FROM compliance.obligation_result o JOIN compliance.scenario s ON s.current_run_id = o.run_id
                WHERE s.id = CAST(? AS uuid) AND o.compliance_status = 'AT_RISK'
                """, Integer.class, scenarioId);
        return total == null ? 0 : total;
    }

    private int runsOf(String scenarioId) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM compliance.calculation_run WHERE scenario_id = CAST(? AS uuid)",
                Integer.class, scenarioId);
        return total == null ? 0 : total;
    }

    private int auditActions(String action) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM compliance.audit_event WHERE action = ?", Integer.class, action);
        return total == null ? 0 : total;
    }

    @Test
    void parameterChangeIsStoredWithItsAuthorAndTimeWithoutTouchingOtherScenarios() throws Exception {
        String a = createSimulation("A");
        String b = createSimulation("B");
        Json untouchedBefore = getJson(SCENARIOS + "/" + a);
        assertThat(untouchedBefore.isNull("$.parametersChangedBy")).isTrue();
        assertThat(untouchedBefore.isNull("$.parametersChangedAt")).isTrue();
        Instant before = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        Json response = changeParameters(b, WIDE_WINDOWS);
        Json stored = getJson(SCENARIOS + "/" + b);

        for (Json view : List.of(response, stored)) {
            assertThat(view.text("$.parameters.referenceDate")).isEqualTo("2026-01-25");
            assertThat(view.integer("$.parameters.trainingWarningDaysShort")).isEqualTo(40);
            assertThat(view.integer("$.parameters.trainingWarningDaysLong")).isEqualTo(40);
            assertThat(view.text("$.parametersChangedBy")).isEqualTo(TRAINER);
            assertThat(Instant.parse(view.text("$.parametersChangedAt"))).isAfterOrEqualTo(before).isBeforeOrEqualTo(Instant.now());
        }
        Json untouchedAfter = getJson(SCENARIOS + "/" + a);
        assertThat(untouchedAfter.text("$.parameters.referenceDate")).isEqualTo("2026-12-10");
        assertThat(untouchedAfter.integer("$.parameters.trainingWarningDaysShort")).isEqualTo(15);
        assertThat(untouchedAfter.isNull("$.parametersChangedBy")).isTrue();
        assertThat(untouchedAfter.isNull("$.parametersChangedAt")).isTrue();
    }

    @Test
    void recalculationDoesNotMoveTheParameterChangeTime() throws Exception {
        importDirectory();
        String b = createSimulation("B");
        changeParameters(b, WIDE_WINDOWS);
        String changedAt = getJson(SCENARIOS + "/" + b).text("$.parametersChangedAt");

        recalculateScenario(b);

        assertThat(getJson(SCENARIOS + "/" + b).text("$.parametersChangedAt")).isEqualTo(changedAt);
    }

    @Test
    void everyViewFollowsTheRequestedScenario() throws Exception {
        importDirectory();
        String a = createSimulation("A");
        String b = createSimulation("B");
        changeParameters(a, NARROW_WINDOWS);
        changeParameters(b, WIDE_WINDOWS);
        String runA = recalculateScenario(a).text("$.runId");
        String runB = recalculateScenario(b).text("$.runId");
        String records = "/api/compliance/courses/C1/records";
        String trace = KPIS + "/COMPLIANCE_RATE/trace";

        assertThat(getWithScenario(DASHBOARD, a).text("$.referenceDate")).isEqualTo("2026-01-20");
        assertThat(getWithScenario(DASHBOARD, b).text("$.referenceDate")).isEqualTo("2026-01-25");
        assertThat(getWithScenario(DASHBOARD, a).text("$.runId")).isEqualTo(runA);
        assertThat(getWithScenario(DASHBOARD, b).text("$.runId")).isEqualTo(runB);
        assertThat(getWithScenario(trace, a).text("$.runId")).isEqualTo(runA);
        assertThat(getWithScenario(trace, b).text("$.runId")).isEqualTo(runB);
        assertThat(getWithScenario(records, a).text("$.obligations.referenceDate")).isEqualTo("2026-01-20");
        assertThat(getWithScenario(records, b).text("$.obligations.referenceDate")).isEqualTo("2026-01-25");
        assertThat(atRiskObligations(a)).isEqualTo(0);
        assertThat(atRiskObligations(b)).isEqualTo(5);
        assertThat(getWithScenario(records, a).integer("$.obligations.atRisk")).isEqualTo(0);
        assertThat(getWithScenario(records, b).integer("$.obligations.atRisk")).isEqualTo(5);
        assertThat(getWithScenario(PEOPLE, b).size("$.items[?(@.atRisk > 0)]")).isEqualTo(5);
        assertThat(getWithScenario(PEOPLE, a).size("$.items[?(@.atRisk > 0)]")).isEqualTo(0);
        String bob = PEOPLE + "/" + personId("bob");
        assertThat(getWithScenario(bob, a).text("$.referenceDate")).isEqualTo("2026-01-20");
        assertThat(getWithScenario(bob, b).text("$.referenceDate")).isEqualTo("2026-01-25");
        assertThat(getWithScenario(bob, a).integer("$.person.atRisk")).isZero();
        assertThat(getWithScenario(bob, b).integer("$.person.atRisk")).isEqualTo(1);
        assertThat(getWithScenario(bob, b).integer("$.detail.headline.dueSoon.inDays")).isEqualTo(10);
    }

    @Test
    void wideningOnlyTheWarningWindowRaisesAtRiskWithoutChangingTheRate() throws Exception {
        importDirectory();
        String a = createSimulation("A");
        String b = createSimulation("B");
        changeParameters(a, NARROW_WINDOWS);
        changeParameters(b, WIDE_SAME_DATE);
        recalculateScenario(a);
        recalculateScenario(b);
        String rateKpi = "$.scopes.all.kpis[?(@.key=='comp')].value";

        assertThat(getWithScenario(DASHBOARD, a).text("$.referenceDate")).isEqualTo("2026-01-20");
        assertThat(getWithScenario(DASHBOARD, b).text("$.referenceDate")).isEqualTo("2026-01-20");
        assertThat(atRiskObligations(a)).isEqualTo(0);
        assertThat(atRiskObligations(b)).isEqualTo(5);
        assertThat(getWithScenario(PEOPLE, a).size("$.items[?(@.atRisk > 0)]")).isEqualTo(0);
        assertThat(getWithScenario(PEOPLE, b).size("$.items[?(@.atRisk > 0)]")).isEqualTo(5);
        assertThat(getWithScenario(DASHBOARD, a).first(rateKpi)).isNotNull()
                .isEqualTo(getWithScenario(DASHBOARD, b).first(rateKpi));
    }

    @Test
    void recalculationKeepsPreviousRunsAndAuditNeverShrinks() throws Exception {
        importDirectory();
        String b = createSimulation("B");
        int auditAtStart = count("audit_event");

        changeParameters(b, WIDE_WINDOWS);
        int auditAfterUpdate = count("audit_event");
        recalculateScenario(b);
        int runsAfterFirst = runsOf(b);
        int auditAfterRecalculation = count("audit_event");
        recalculateScenario(b);
        int runsAfterSecond = runsOf(b);
        resetScenario(b);
        int auditAfterReset = count("audit_event");

        assertThat(runsAfterFirst).isEqualTo(1);
        assertThat(runsAfterSecond).isEqualTo(2);
        assertThat(auditAfterUpdate).isGreaterThan(auditAtStart);
        assertThat(auditAfterRecalculation).isGreaterThanOrEqualTo(auditAfterUpdate);
        assertThat(auditAfterReset).isGreaterThan(auditAfterRecalculation);
        assertThat(auditActions("SCENARIO_PARAMETERS_CHANGED")).isEqualTo(1);
    }

    @Test
    void resetRestoresTheDefaultsAndTheirResults() throws Exception {
        importDirectory();
        String a = createSimulation("A");
        String b = createSimulation("B");
        changeParameters(b, WIDE_SAME_DATE);
        recalculateScenario(b);
        assertThat(atRiskObligations(b)).isEqualTo(5);

        Json reset = resetScenario(b);
        recalculateScenario(a);
        recalculateScenario(b);

        assertThat(reset.text("$.parameters.referenceDate")).isEqualTo("2026-12-10");
        assertThat(reset.integer("$.parameters.trainingWarningDaysShort")).isEqualTo(15);
        assertThat(reset.integer("$.parameters.trainingWarningDaysLong")).isEqualTo(30);
        assertThat(reset.integer("$.parameters.certificationWarningDays")).isEqualTo(60);
        assertThat(reset.text("$.parametersChangedBy")).isEqualTo(TRAINER);
        assertThat(auditActions("SCENARIO_RESET")).isEqualTo(1);
        assertThat(getWithScenario(DASHBOARD, b).text("$.referenceDate")).isEqualTo(getWithScenario(DASHBOARD, a).text("$.referenceDate"));
        assertThat(atRiskObligations(b)).isEqualTo(atRiskObligations(a));
        assertThat(atRiskObligations(b)).isEqualTo(atRiskObligations("00000000-0000-0000-0000-000000000001"));
        assertThat(atRiskObligations(b)).isEqualTo(0);
    }

    @Test
    void unknownScenarioIsNotFoundForCourseRecords() throws Exception {
        mockMvc.perform(get("/api/compliance/courses/C1/records").with(training()).param("scenarioId", unknownId().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void parameterChangeIsRestrictedToTraining() throws Exception {
        String path = BASELINE + "/parameters";
        String b = createSimulation("B");
        String simulationPath = SCENARIOS + "/" + b + "/parameters";

        mockMvc.perform(put(path).with(training()).contentType(MediaType.APPLICATION_JSON).content(WIDE_WINDOWS))
                .andExpect(status().isConflict());
        for (var user : List.of(employee("ana"), manager("mgra"), finance())) {
            mockMvc.perform(put(simulationPath).with(user).contentType(MediaType.APPLICATION_JSON).content(WIDE_WINDOWS))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(put(simulationPath).contentType(MediaType.APPLICATION_JSON).content(WIDE_WINDOWS))
                .andExpect(status().isUnauthorized());
    }
}
