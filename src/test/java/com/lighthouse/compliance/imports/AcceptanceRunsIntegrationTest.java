package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@TestPropertySource(properties = "lighthouse.imports.poll-interval=PT0.24S")
class AcceptanceRunsIntegrationTest extends AbstractImportIntegrationTest {

    private static final String RUNS = "/api/compliance/acceptance/runs";
    private static final String LATEST = RUNS + "/latest";
    private static final String REPORT = LATEST + "/report.csv";
    private static final String EXECUTED_AT = "2026-12-11T10:15:30Z";

    @BeforeEach
    void truncateRunTables() {
        jdbc.execute("TRUNCATE compliance.acceptance_case_result, compliance.acceptance_run");
    }

    private static String run(String... cases) {
        return "{\"executedAt\":\"" + EXECUTED_AT + "\",\"environment\":\"local\",\"cases\":[" + String.join(",", cases) + "]}";
    }

    private static String item(String caseId, String result, String observed) {
        return "{\"caseId\":\"" + caseId + "\",\"role\":\"Training\",\"result\":\"" + result + "\",\"observed\":\""
                + observed + "\",\"evidence\":\"shot-" + caseId + ".png\"}";
    }

    private ResultActions record(String body, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(post(RUNS).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions record(String body) throws Exception {
        return record(body, training());
    }

    @Test
    void latestPadsMissingCasesAsNotExecuted() throws Exception {
        Json created = json(record(run(item("AT03", "PASSED", "Opened"), item("AT16", "FAILED", "Broken")))
                .andExpect(status().isCreated()));

        Json latest = getJson(LATEST);

        assertThat(latest.text("$.runId")).isEqualTo(created.text("$.runId"));
        assertThat(latest.text("$.executedAt")).isEqualTo(EXECUTED_AT);
        assertThat(latest.text("$.environment")).isEqualTo("local");
        assertThat(latest.text("$.recordedBy")).isEqualTo("pedro.almeida.training");
        assertThat(created.size("$.cases")).isEqualTo(17);
        assertThat(latest.size("$.cases")).isEqualTo(17);
        assertThat(latest.texts("$.cases[*].caseId")).containsExactly("AT01", "AT02", "AT03", "AT04", "AT05", "AT06", "AT07",
                "AT08", "AT09", "AT10", "AT11", "AT12", "AT13", "AT14", "AT15", "AT16", "AT17");
        assertThat(latest.text("$.cases[2].result")).isEqualTo("PASSED");
        assertThat(latest.text("$.cases[2].role")).isEqualTo("Training");
        assertThat(latest.text("$.cases[2].observed")).isEqualTo("Opened");
        assertThat(latest.text("$.cases[2].evidence")).isEqualTo("shot-AT03.png");
        assertThat(latest.text("$.cases[15].result")).isEqualTo("FAILED");
        assertThat(latest.text("$.cases[0].result")).isEqualTo("NOT_EXECUTED");
        assertThat(latest.text("$.cases[0].observed")).isEmpty();
        assertThat(latest.text("$.cases[0].evidence")).isEmpty();
        assertThat(count("audit_event")).isEqualTo(1);
    }

    @Test
    void latestReturnsTheMostRecentlyExecutedRun() throws Exception {
        record(run(item("AT01", "PASSED", "first"))).andExpect(status().isCreated());
        record(run(item("AT01", "FAILED", "second"))).andExpect(status().isCreated());

        assertThat(getJson(LATEST).text("$.cases[0].observed")).isEqualTo("second");
    }

    @Test
    void latestIsNotFoundWithoutRuns() throws Exception {
        fetch(LATEST).andExpect(status().isNotFound());
        fetch(REPORT).andExpect(status().isNotFound());
    }

    @Test
    void reportIsAnRfc4180CsvWithSeventeenRows() throws Exception {
        record(run(item("AT02", "PASSED", "Saw \\\"two\\\", then three"))).andExpect(status().isCreated());

        ResultActions report = fetch(REPORT).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"acceptance-report-2026-12-11.csv\""));
        String body = report.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> lines = List.of(body.substring(1).split("\r\n"));

        assertThat(lines).hasSize(18);
        assertThat(lines.getFirst()).isEqualTo("CaseID,Result,Role,Observed outcome,Evidence,Executed at");
        assertThat(lines.get(1)).isEqualTo("AT01,NOT_EXECUTED,,,,");
        assertThat(lines.get(2)).isEqualTo("AT02,PASSED,Training,\"Saw \"\"two\"\", then three\",shot-AT02.png," + EXECUTED_AT);
    }

    @Test
    void invalidBodiesAreRejected() throws Exception {
        record(run(item("AT18", "PASSED", "x"))).andExpect(status().isBadRequest());
        record(run(item("AT00", "PASSED", "x"))).andExpect(status().isBadRequest());
        record(run(item("AT01", "MAYBE", "x"))).andExpect(status().isBadRequest());
        record(run(item("AT01", "PASSED", "x"), item("AT01", "FAILED", "y"))).andExpect(status().isBadRequest());
        record(run(item("AT01", "PASSED", "x".repeat(4001)))).andExpect(status().isBadRequest());
        record("{\"executedAt\":\"yesterday\",\"environment\":\"local\",\"cases\":[]}").andExpect(status().isBadRequest());
        record("{\"executedAt\":\"" + EXECUTED_AT + "\",\"environment\":\"\",\"cases\":[]}").andExpect(status().isBadRequest());
        assertThat(count("acceptance_run")).isZero();
    }

    @Test
    void onlyTrainingCanUseTheRunEndpoints() throws Exception {
        for (RequestPostProcessor user : List.of(asUser("e", "ana", "ROLE_EMPLOYEE"), asUser("m", "mgr", "ROLE_MANAGER"),
                asUser("f", "fin", "ROLE_FINANCE"))) {
            record(run(item("AT01", "PASSED", "x")), user).andExpect(status().isForbidden());
            fetch(LATEST, user).andExpect(status().isForbidden());
            fetch(REPORT, user).andExpect(status().isForbidden());
        }
        mockMvc.perform(get(LATEST)).andExpect(status().isUnauthorized());
        assertThat(count("acceptance_run")).isZero();
    }
}
