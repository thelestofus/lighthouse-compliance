package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.Fixtures;
import com.lighthouse.compliance.support.Json;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@TestPropertySource(properties = "lighthouse.imports.poll-interval=PT0.2S")
class ImportApiIntegrationTest extends AbstractImportIntegrationTest {

    private record Expected(int rowsRead, int accepted, int rejected, int added, int updated, int skipped,
            int rowsWithWarnings, int errors, int warnings, int infos) {
    }

    private static void assertFile(Json batch, int index, Expected expected) {
        String file = "$.files[" + index + "]";
        assertThat(batch.text(file + ".status")).isEqualTo("PROCESSED");
        assertThat(batch.integer(file + ".counts.rowsRead")).isEqualTo(expected.rowsRead());
        assertThat(batch.integer(file + ".counts.accepted")).isEqualTo(expected.accepted());
        assertThat(batch.integer(file + ".counts.rejected")).isEqualTo(expected.rejected());
        assertThat(batch.integer(file + ".counts.added")).isEqualTo(expected.added());
        assertThat(batch.integer(file + ".counts.updated")).isEqualTo(expected.updated());
        assertThat(batch.integer(file + ".counts.skipped")).isEqualTo(expected.skipped());
        assertThat(batch.integer(file + ".counts.rowsWithWarnings")).isEqualTo(expected.rowsWithWarnings());
        assertThat(batch.integer(file + ".counts.unmatched")).isEqualTo(expected.added() + expected.updated() + expected.skipped());
        assertThat(batch.integer(file + ".diagnostics.error")).isEqualTo(expected.errors());
        assertThat(batch.integer(file + ".diagnostics.warning")).isEqualTo(expected.warnings());
        assertThat(batch.integer(file + ".diagnostics.info")).isEqualTo(expected.infos());
    }

    private static void assertFileIdentity(Json batch, int index, String name, String type, String start, String end) {
        String file = "$.files[" + index + "]";
        assertThat(batch.text(file + ".fileName")).isEqualTo(name);
        assertThat(batch.text(file + ".datasetType")).isEqualTo(type);
        assertThat(batch.text(file + ".datasetKind")).isEqualTo("REFERENCE");
        assertThat(batch.text(file + ".periodStart")).isEqualTo(start);
        assertThat(batch.text(file + ".periodEnd")).isEqualTo(end);
        assertThat(batch.text(file + ".sha256")).hasSize(64).matches("[0-9a-f]{64}");
    }

    private void assertSummary(Json summary, int sourceRows) {
        assertThat(summary.size("$.providers")).isEqualTo(3);

        assertThat(summary.text("$.providers[0].provider")).isEqualTo("IFCAM");
        assertThat(summary.integer("$.providers[0].activities")).isEqualTo(5);
        assertThat(summary.integer("$.providers[0].completed")).isEqualTo(2);
        assertThat(summary.integer("$.providers[0].people")).isEqualTo(5);
        assertThat(summary.decimal("$.providers[0].observedHours")).isEqualByComparingTo("22.1");
        assertThat(summary.integer("$.providers[0].activitiesWithoutHours")).isEqualTo(1);
        assertThat(summary.integer("$.providers[0].sourceRows")).isEqualTo(sourceRows);

        assertThat(summary.text("$.providers[1].provider")).isEqualTo("LINKEDIN_LEARNING");
        assertThat(summary.integer("$.providers[1].activities")).isEqualTo(5);
        assertThat(summary.integer("$.providers[1].completed")).isEqualTo(2);
        assertThat(summary.integer("$.providers[1].people")).isEqualTo(4);
        assertThat(summary.decimal("$.providers[1].observedHours")).isEqualByComparingTo("5.25");
        assertThat(summary.integer("$.providers[1].activitiesWithoutHours")).isEqualTo(1);
        assertThat(summary.integer("$.providers[1].sourceRows")).isEqualTo(sourceRows);

        assertThat(summary.text("$.providers[2].provider")).isEqualTo("PLURALSIGHT");
        assertThat(summary.integer("$.providers[2].activities")).isEqualTo(5);
        assertThat(summary.integer("$.providers[2].completed")).isEqualTo(2);
        assertThat(summary.integer("$.providers[2].people")).isEqualTo(4);
        assertThat(summary.decimal("$.providers[2].observedHours")).isEqualByComparingTo("5.25");
        assertThat(summary.integer("$.providers[2].activitiesWithoutHours")).isEqualTo(1);
        assertThat(summary.integer("$.providers[2].sourceRows")).isEqualTo(sourceRows);
    }

    @Test
    void firstImportQueuesThenProcessesTheThreeFixtures() throws Exception {
        var accepted = upload(training(), allFixtures())
                .andExpect(status().isAccepted())
                .andReturn().getResponse();
        Json queued = Json.of(accepted.getContentAsString(StandardCharsets.UTF_8));
        String batchId = queued.text("$.id");

        assertThat(accepted.getHeader("Location")).isEqualTo("/api/compliance/imports/" + batchId);
        assertThat(queued.text("$.status")).isEqualTo("QUEUED");
        assertThat(queued.text("$.requestedBy")).isEqualTo("pedro.almeida.training");
        assertThat(queued.integer("$.filesTotal")).isEqualTo(3);
        assertThat(queued.size("$.files")).isEqualTo(3);
        assertThat(queued.text("$.files[0].status")).isEqualTo("PENDING");
        assertThat(queued.text("$.files[1].status")).isEqualTo("PENDING");
        assertThat(queued.text("$.files[2].status")).isEqualTo("PENDING");
        assertThat(queued.text("$.files[0].fileName")).isEqualTo(Fixtures.IFCAM_FILE);
        assertThat(queued.text("$.files[1].fileName")).isEqualTo(Fixtures.LINKEDIN_FILE);
        assertThat(queued.text("$.files[2].fileName")).isEqualTo(Fixtures.PLURALSIGHT_FILE);

        awaitCompleted(batchId);
        Json batch = getJson(IMPORTS + "/" + batchId);

        assertThat(batch.text("$.status")).isEqualTo("COMPLETED");
        assertThat(batch.integer("$.filesProcessed")).isEqualTo(3);
        assertThat(batch.isNull("$.failure")).isTrue();
        assertThat(batch.isNull("$.finishedAt")).isFalse();
        assertFileIdentity(batch, 0, Fixtures.IFCAM_FILE, "IFCAM_ACTIVITY", null, "2026-11-18");
        assertFileIdentity(batch, 1, Fixtures.LINKEDIN_FILE, "LINKEDIN_ACTIVITY", "2026-09-30", "2026-10-31");
        assertFileIdentity(batch, 2, Fixtures.PLURALSIGHT_FILE, "PLURALSIGHT_ACTIVITY", "2026-10-01", "2026-10-31");
        assertFile(batch, 0, new Expected(6, 5, 1, 5, 0, 0, 1, 1, 1, 3));
        assertFile(batch, 1, new Expected(6, 5, 1, 5, 0, 0, 0, 1, 0, 1));
        assertFile(batch, 2, new Expected(6, 5, 1, 5, 0, 0, 0, 1, 0, 1));
        assertThat(batch.integer("$.totals.rowsRead")).isEqualTo(18);
        assertThat(batch.integer("$.totals.accepted")).isEqualTo(15);
        assertThat(batch.integer("$.totals.rejected")).isEqualTo(3);
        assertThat(batch.integer("$.totals.added")).isEqualTo(15);
        assertThat(batch.integer("$.totals.updated")).isZero();
        assertThat(batch.integer("$.totals.skipped")).isZero();
        assertSummary(getJson("/api/compliance/activities/summary"), 5);
    }

    @Test
    void importingTheSameFilesAgainSkipsEveryRow() throws Exception {
        importAndWait(allFixtures());
        Json firstSummary = getJson("/api/compliance/activities/summary");
        String secondBatchId = importAndWait(allFixtures());

        Json second = getJson(IMPORTS + "/" + secondBatchId);

        assertFile(second, 0, new Expected(6, 5, 1, 0, 0, 5, 1, 1, 1, 3));
        assertFile(second, 1, new Expected(6, 5, 1, 0, 0, 5, 0, 1, 0, 1));
        assertFile(second, 2, new Expected(6, 5, 1, 0, 0, 5, 0, 1, 0, 1));
        Json secondSummary = getJson("/api/compliance/activities/summary");
        for (int index = 0; index < 3; index++) {
            String provider = "$.providers[" + index + "]";
            assertThat(secondSummary.text(provider + ".provider")).isEqualTo(firstSummary.text(provider + ".provider"));
            assertThat(secondSummary.integer(provider + ".activities")).isEqualTo(firstSummary.integer(provider + ".activities"));
            assertThat(secondSummary.integer(provider + ".completed")).isEqualTo(firstSummary.integer(provider + ".completed"));
            assertThat(secondSummary.integer(provider + ".people")).isEqualTo(firstSummary.integer(provider + ".people"));
            assertThat(secondSummary.decimal(provider + ".observedHours"))
                    .isEqualByComparingTo(firstSummary.decimal(provider + ".observedHours"));
            assertThat(secondSummary.integer(provider + ".sourceRows"))
                    .isEqualTo(firstSummary.integer(provider + ".sourceRows") * 2);
        }
        assertSummary(secondSummary, 10);
    }

    @Test
    void commaMinutesDiagnosticKeepsTheRawValueAndOutcome() throws Exception {
        String batchId = importAndWait(allFixtures());
        Json batch = getJson(IMPORTS + "/" + batchId);
        String ifcamFileId = batch.text("$.files[0].id");

        Json page = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + ifcamFileId + "&severity=WARNING");

        assertThat(page.integer("$.totalItems")).isEqualTo(1);
        assertThat(page.size("$.items")).isEqualTo(1);
        assertThat(page.text("$.items[0].fileId")).isEqualTo(ifcamFileId);
        assertThat(page.text("$.items[0].fileName")).isEqualTo(Fixtures.IFCAM_FILE);
        assertThat(page.integer("$.items[0].rowNumber")).isEqualTo(4);
        assertThat(page.text("$.items[0].severity")).isEqualTo("WARNING");
        assertThat(page.text("$.items[0].code")).isEqualTo("MINUTES_COMMA_INTERPRETED");
        assertThat(page.text("$.items[0].column")).isEqualTo("Temps passé (min)");
        assertThat(page.text("$.items[0].rawValue")).isEqualTo("1,146");
        assertThat(page.text("$.items[0].outcome")).isEqualTo("READ_AS_THOUSANDS");
    }

    @Test
    void unknownHeaderRejectsOnlyThatFile() throws Exception {
        MockMultipartFile unknown = csv("Pluralsight_CourseSummary_202609.csv", Csv.withBom("Alpha,Beta\r\n1,2\r\n"));

        String batchId = importAndWait(unknown, fixture(Fixtures.IFCAM_FILE));
        Json batch = getJson(IMPORTS + "/" + batchId);

        assertThat(batch.text("$.status")).isEqualTo("COMPLETED");
        assertThat(batch.integer("$.filesProcessed")).isEqualTo(2);
        assertThat(batch.text("$.files[0].status")).isEqualTo("REJECTED");
        assertThat(batch.isNull("$.files[0].datasetType")).isTrue();
        assertThat(batch.isNull("$.files[0].datasetKind")).isTrue();
        assertThat(batch.integer("$.files[0].diagnostics.error")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].diagnostics.warning")).isZero();
        assertThat(batch.integer("$.files[0].diagnostics.info")).isZero();
        assertThat(batch.text("$.files[1].status")).isEqualTo("PROCESSED");
        assertThat(batch.text("$.files[1].datasetType")).isEqualTo("IFCAM_ACTIVITY");

        Json diagnostics = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + batch.text("$.files[0].id"));
        assertThat(diagnostics.integer("$.totalItems")).isEqualTo(1);
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("UNKNOWN_FORMAT");
        assertThat(diagnostics.text("$.items[0].severity")).isEqualTo("ERROR");
        assertThat(diagnostics.isNull("$.items[0].rowNumber")).isTrue();
        assertThat(diagnostics.text("$.items[0].outcome")).isEqualTo("FILE_REJECTED");
    }

    @Test
    void reimportedActivitiesListTheirSourcesOldestFirst() throws Exception {
        String first = importAndWait(allFixtures());
        String second = importAndWait(allFixtures());

        Json page = getJson("/api/compliance/activities?provider=PLURALSIGHT");

        assertThat(page.integer("$.totalItems")).isEqualTo(5);
        assertThat(page.size("$.items")).isEqualTo(5);
        assertThat(page.text("$.items[0].sourceEmail")).isEqualTo("ana.silva@example.invalid");
        assertThat(page.text("$.items[0].contentId")).isEqualTo("P1");
        assertThat(page.text("$.items[1].contentId")).isEqualTo("P4");
        assertThat(page.text("$.items[2].sourceEmail")).isEqualTo("bruno.costa@example.invalid");
        assertThat(page.text("$.items[3].contentId")).isEqualTo("P2");
        assertThat(page.text("$.items[4].contentId")).isEqualTo("P2");
        assertThat(page.bool("$.items[0].completed")).isTrue();
        assertThat(page.decimal("$.items[0].progressPercent")).isEqualByComparingTo("100");
        assertThat(page.decimal("$.items[0].observedHours")).isEqualByComparingTo("1.5");
        assertThat(page.decimal("$.items[0].estimatedHours")).isEqualByComparingTo("2");
        assertThat(page.text("$.items[0].activityDate")).isEqualTo("2026-10-10");
        assertThat(page.text("$.items[0].identityStatus")).isEqualTo("PENDING");
        assertThat(page.bool("$.items[2].completed")).isFalse();
        assertThat(page.decimal("$.items[2].progressPercent")).isEqualByComparingTo("50");
        assertThat(page.isNull("$.items[1].observedHours")).isTrue();
        for (int index = 0; index < 5; index++) {
            String item = "$.items[" + index + "]";
            assertThat(page.size(item + ".sources")).isEqualTo(2);
            assertThat(page.text(item + ".sources[0].batchId")).isEqualTo(first);
            assertThat(page.text(item + ".sources[0].fileName")).isEqualTo(Fixtures.PLURALSIGHT_FILE);
            assertThat(page.text(item + ".sources[0].outcome")).isEqualTo("CREATED");
            assertThat(page.text(item + ".sources[1].batchId")).isEqualTo(second);
            assertThat(page.text(item + ".sources[1].fileName")).isEqualTo(Fixtures.PLURALSIGHT_FILE);
            assertThat(page.text(item + ".sources[1].outcome")).isEqualTo("UNCHANGED");
        }
        assertThat(page.integer("$.items[0].sources[0].rowNumber")).isEqualTo(2);
        assertThat(page.integer("$.items[2].sources[0].rowNumber")).isEqualTo(3);
    }

    @Test
    void missingTokenIsUnauthorizedAndStoresNothing() throws Exception {
        MockMultipartHttpServletRequestBuilder post = MockMvcRequestBuilders.multipart(IMPORTS)
                .file(fixture(Fixtures.IFCAM_FILE));

        mockMvc.perform(post)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mockMvc.perform(get(IMPORTS))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));

        assertNothingStored();
    }

    @Test
    void employeeAndFinanceAreForbiddenAndStoreNothing() throws Exception {
        var employee = asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE");
        var finance = asUser("finance-1", "fabio.finance", "ROLE_FINANCE");

        for (var user : new RequestPostProcessor[] {employee, finance}) {
            upload(user, fixture(Fixtures.IFCAM_FILE))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
            fetch(IMPORTS, user).andExpect(status().isForbidden());
            fetch("/api/compliance/activities/summary", user).andExpect(status().isForbidden());
            fetch("/api/compliance/activities", user).andExpect(status().isForbidden());
        }

        assertNothingStored();
    }

    @Test
    void requestWithoutFilesIsBadRequest() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.multipart(IMPORTS).with(training()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        assertNothingStored();
    }

    @Test
    void emptyFileIsBadRequest() throws Exception {
        upload(training(), csv("empty.csv", new byte[0]))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        assertNothingStored();
    }

    @Test
    void unknownBatchIsNotFound() throws Exception {
        String unknown = UUID.randomUUID().toString();

        fetch(IMPORTS + "/" + unknown)
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        fetch(IMPORTS + "/" + unknown + "/diagnostics").andExpect(status().isNotFound());
    }

    @Test
    void diagnosticsOfAnotherBatchFileAreNotFound() throws Exception {
        String first = importAndWait(fixture(Fixtures.IFCAM_FILE));
        String second = importAndWait(fixture(Fixtures.LINKEDIN_FILE));
        String firstFileId = getJson(IMPORTS + "/" + first).text("$.files[0].id");

        fetch(IMPORTS + "/" + second + "/diagnostics?fileId=" + firstFileId)
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void validIncomingCorrelationIdIsEchoed() throws Exception {
        mockMvc.perform(get(IMPORTS).header("X-Correlation-Id", "test-corr-12345").with(training()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "test-corr-12345"));
    }

    @Test
    void invalidIncomingCorrelationIdIsReplaced() throws Exception {
        String replaced = mockMvc.perform(get(IMPORTS).header("X-Correlation-Id", "bad id!").with(training()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("X-Correlation-Id");

        assertThat(replaced).isNotEqualTo("bad id!").matches("[A-Za-z0-9._-]{8,64}");
    }

    @Test
    void problemResponseCarriesTheCorrelationId() throws Exception {
        var response = mockMvc.perform(get(IMPORTS + "/" + UUID.randomUUID())
                        .header("X-Correlation-Id", "test-corr-12345").with(training()))
                .andExpect(status().isNotFound())
                .andReturn().getResponse();

        Json problem = Json.of(response.getContentAsString(StandardCharsets.UTF_8));
        assertThat(problem.text("$.correlationId")).isEqualTo("test-corr-12345");
        assertThat(problem.integer("$.status")).isEqualTo(404);
    }
}
