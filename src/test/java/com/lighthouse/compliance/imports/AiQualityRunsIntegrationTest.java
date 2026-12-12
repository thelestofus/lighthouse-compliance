package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@TestPropertySource(properties = "lighthouse.imports.poll-interval=PT0.26S")
class AiQualityRunsIntegrationTest extends AbstractImportIntegrationTest {

    private static final String RUNS = "/api/compliance/ai-quality/runs";
    private static final String LATEST = RUNS + "/latest";
    private static final String EXECUTED_AT = "2026-12-11T10:15:30Z";

    private static RequestPostProcessor admin() {
        return asUser("admin-1", "quality.admin", "ROLE_ADMIN");
    }

    @BeforeEach
    void truncateRunTables() {
        jdbc.execute("TRUNCATE compliance.ai_quality_item, compliance.ai_quality_run");
    }

    private static String run(String... items) {
        return "{\"executedAt\":\"" + EXECUTED_AT + "\",\"mode\":\"live\",\"environment\":\"local\",\"items\":["
                + String.join(",", items) + "]}";
    }

    private static String item(String question, String matched) {
        return "{\"role\":\"Employee\",\"language\":\"en\",\"question\":\"" + question + "\",\"metric\":\"AT12\","
                + "\"scope\":\"own\",\"expected\":\"yes\",\"actual\":\"yes\",\"matched\":" + matched + ",\"evidence\":\"log\"}";
    }

    private ResultActions record(String body, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(post(RUNS).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void latestReturnsItemsInPositionOrderWithCounts() throws Exception {
        Json created = json(record(run(item("q0", "true"), item("q1", "false"), item("q2", "null"), item("q3", "true")), admin())
                .andExpect(status().isCreated()));

        Json latest = json(fetch(LATEST, admin()).andExpect(status().isOk()));

        assertThat(latest.text("$.runId")).isEqualTo(created.text("$.runId"));
        assertThat(latest.text("$.executedAt")).isEqualTo(EXECUTED_AT);
        assertThat(latest.text("$.mode")).isEqualTo("live");
        assertThat(latest.text("$.environment")).isEqualTo("local");
        assertThat(latest.text("$.recordedBy")).isEqualTo("quality.admin");
        assertThat(latest.integer("$.counts.total")).isEqualTo(4);
        assertThat(latest.integer("$.counts.matched")).isEqualTo(2);
        assertThat(latest.integer("$.counts.mismatched")).isEqualTo(1);
        assertThat(latest.integer("$.counts.notExecuted")).isEqualTo(1);
        assertThat(latest.texts("$.items[*].question")).containsExactly("q0", "q1", "q2", "q3");
        assertThat(latest.integer("$.items[3].position")).isEqualTo(3);
        assertThat(latest.bool("$.items[1].matched")).isFalse();
        assertThat(latest.isNull("$.items[2].matched")).isTrue();
        assertThat(latest.text("$.items[0].role")).isEqualTo("Employee");
        assertThat(latest.text("$.items[0].language")).isEqualTo("en");
        assertThat(latest.text("$.items[0].metric")).isEqualTo("AT12");
        assertThat(latest.text("$.items[0].scope")).isEqualTo("own");
        assertThat(latest.text("$.items[0].expected")).isEqualTo("yes");
        assertThat(latest.text("$.items[0].actual")).isEqualTo("yes");
        assertThat(latest.text("$.items[0].evidence")).isEqualTo("log");
        assertThat(created.integer("$.counts.total")).isEqualTo(4);
        assertThat(count("audit_event")).isEqualTo(1);
    }

    @Test
    void latestIsNotFoundWithoutRuns() throws Exception {
        fetch(LATEST, admin()).andExpect(status().isNotFound());
    }

    @Test
    void invalidBodiesAreRejected() throws Exception {
        record(run(), admin()).andExpect(status().isBadRequest());
        record(run("{\"question\":\"\"}"), admin()).andExpect(status().isBadRequest());
        record(run(item("x".repeat(4001), "true")), admin()).andExpect(status().isBadRequest());
        record(run(item("q", "\"maybe\"")), admin()).andExpect(status().isBadRequest());
        assertThat(count("ai_quality_run")).isZero();
    }

    @Test
    void onlyAdminCanUseTheRunEndpoints() throws Exception {
        for (RequestPostProcessor user : List.of(training(), asUser("e", "ana", "ROLE_EMPLOYEE"), asUser("m", "mgr", "ROLE_MANAGER"),
                asUser("f", "fin", "ROLE_FINANCE"))) {
            record(run(item("q", "true")), user).andExpect(status().isForbidden());
            fetch(LATEST, user).andExpect(status().isForbidden());
        }
        assertThat(count("ai_quality_run")).isZero();
    }
}
