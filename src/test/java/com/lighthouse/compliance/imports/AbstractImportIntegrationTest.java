package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.CsvHeaders;
import com.lighthouse.compliance.support.Fixtures;
import com.lighthouse.compliance.support.Json;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestPropertySource(properties = {
        "lighthouse.security.issuer=https://issuer.example.invalid/realms/lighthouse",
        "lighthouse.security.jwk-set-uri=https://issuer.example.invalid/realms/lighthouse/certs",
        "lighthouse.security.audience=lighthouse-api"
})
abstract class AbstractImportIntegrationTest {

    static final String IMPORTS = "/api/compliance/imports";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.4.1-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void truncateTables() {
        jdbc.update("UPDATE compliance.scenario SET current_run_id = NULL");
        jdbc.update("DELETE FROM compliance.scenario WHERE kind = 'SIMULATION'");
        jdbc.execute("TRUNCATE compliance.calculation_diagnostic, compliance.activity_identity, compliance.kpi_result, "
                + "compliance.rate_result, compliance.obligation_result, compliance.person_result, compliance.calculation_run, "
                + "compliance.person");
        jdbc.execute("TRUNCATE compliance.outbox_event, compliance.processed_event, compliance.recalculation_request, "
                + "compliance.published_completion, compliance.certification_projection, compliance.assignment_projection, "
                + "compliance.request_projection, compliance.course_projection");
        jdbc.execute("TRUNCATE compliance.source_record_row, compliance.source_record, compliance.learning_activity_source_row, compliance.learning_activity, "
                + "compliance.import_diagnostic, compliance.import_file_content, compliance.import_file, "
                + "compliance.import_batch, compliance.audit_event");
    }

    static RequestPostProcessor asUser(String subject, String username, String role) {
        return jwt()
                .jwt(token -> token.subject(subject)
                        .claim("preferred_username", username)
                        .claim("email", username + "@example.invalid"))
                .authorities(new SimpleGrantedAuthority(role));
    }

    static RequestPostProcessor training() {
        return asUser("training-1", "pedro.almeida.training", "ROLE_TRAINING");
    }

    static MockMultipartFile csv(String name, byte[] content) {
        return new MockMultipartFile("files", name, "text/csv", content);
    }

    static MockMultipartFile fixture(String name) {
        return csv(name, Fixtures.bytes(name));
    }

    static MockMultipartFile[] allFixtures() {
        return new MockMultipartFile[] {
                fixture(Fixtures.IFCAM_FILE), fixture(Fixtures.LINKEDIN_FILE), fixture(Fixtures.PLURALSIGHT_FILE)};
    }

    static byte[] smallPluralsight() {
        return ("﻿" + CsvHeaders.PLURALSIGHT + "\r\n"
                + "Account,Team,Ana,Example,ana@example.invalid,,2026-10-01,Course,P1,Path,2,2026-10-10,2026,10,1.5,1,,,\r\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    ResultActions upload(RequestPostProcessor user, MockMultipartFile... files) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart(IMPORTS);
        for (MockMultipartFile file : files) {
            request.file(file);
        }
        return mockMvc.perform(request.with(user));
    }

    ResultActions fetch(String path) throws Exception {
        return fetch(path, training());
    }

    ResultActions fetch(String path, RequestPostProcessor user) throws Exception {
        MockHttpServletRequestBuilder request = get(path);
        return mockMvc.perform(request.with(user));
    }

    Json json(ResultActions result) throws Exception {
        return Json.of(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    Json getJson(String path) throws Exception {
        return json(fetch(path).andExpect(status().isOk()));
    }

    String importAndWait(MockMultipartFile... files) throws Exception {
        ResultActions accepted = upload(training(), files)
                .andExpect(status().isAccepted());
        String batchId = json(accepted).text("$.id");
        awaitCompleted(batchId);
        return batchId;
    }

    void awaitCompleted(String batchId) {
        await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(200)).untilAsserted(
                () -> assertThat(getJson(IMPORTS + "/" + batchId).text("$.status")).isEqualTo("COMPLETED"));
    }

    int count(String table) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM compliance." + table, Integer.class);
        return total == null ? 0 : total;
    }

    void assertNothingStored() {
        assertThat(count("import_batch")).isZero();
        assertThat(count("import_file")).isZero();
        assertThat(count("import_file_content")).isZero();
        assertThat(count("import_diagnostic")).isZero();
        assertThat(count("audit_event")).isZero();
    }
}
