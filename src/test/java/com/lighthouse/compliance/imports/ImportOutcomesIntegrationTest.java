package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.spi.ILoggingEvent;
import com.lighthouse.compliance.support.CsvHeaders;
import com.lighthouse.compliance.support.Fixtures;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.LogCapture;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@TestPropertySource(properties = "lighthouse.imports.poll-interval=PT0.3S")
class ImportOutcomesIntegrationTest extends AbstractImportIntegrationTest {

    private static final String CORRELATION_ID = "import-corr-12345";

    private static byte[] pluralsight(String... rows) {
        return ("﻿" + CsvHeaders.PLURALSIGHT + "\r\n" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private static String pluralsightRow(String contentId, String hours) {
        return "Account,Team,Ana,Example,ana@example.invalid,,2026-10-01,Course," + contentId + ",Path,2,2026-10-10,2026,10,"
                + hours + ",1,,,";
    }

    private void awaitStatus(String batchId, String expected) {
        await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(200)).untilAsserted(
                () -> assertThat(getJson(IMPORTS + "/" + batchId).text("$.status")).isEqualTo(expected));
    }

    private String importWithoutWaiting(MockMultipartFile... files) throws Exception {
        return json(upload(training(), files).andExpect(status().isAccepted())).text("$.id");
    }

    private Json diagnosticsOf(String batchId, int fileIndex) throws Exception {
        String fileId = getJson(IMPORTS + "/" + batchId).text("$.files[" + fileIndex + "].id");
        return getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + fileId);
    }

    @Test
    void repeatedKeyInsideOneFileKeepsEveryRowWithASuffixedKey() throws Exception {
        MockMultipartFile repeated = csv(Fixtures.PLURALSIGHT_FILE, pluralsight(pluralsightRow("P1", "1.5"), pluralsightRow("P1", "1.5")));

        String batchId = importAndWait(repeated);

        Json batch = getJson(IMPORTS + "/" + batchId);
        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(2);
        assertThat(batch.integer("$.files[0].diagnostics.info")).isEqualTo(1);
        Json diagnostics = diagnosticsOf(batchId, 0);
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("REPEATED_KEY_IN_FILE");
        assertThat(diagnostics.integer("$.items[0].rowNumber")).isEqualTo(3);
        assertThat(diagnostics.text("$.items[0].outcome")).isEqualTo("KEPT_AS_SEPARATE_ATTEMPT");
        List<String> keys = jdbc.queryForList("SELECT natural_key FROM compliance.learning_activity ORDER BY natural_key", String.class);
        assertThat(keys).containsExactly(
                "pluralsight|ana@example.invalid|P1|2026-10", "pluralsight|ana@example.invalid|P1|2026-10#2");
    }

    @Test
    void changedRowCountsAsUpdatedWithUpdatedProvenance() throws Exception {
        importAndWait(csv(Fixtures.PLURALSIGHT_FILE, pluralsight(pluralsightRow("P1", "1.5"))));

        String second = importAndWait(csv(Fixtures.PLURALSIGHT_FILE, pluralsight(pluralsightRow("P1", "2.5"))));

        Json batch = getJson(IMPORTS + "/" + second);
        assertThat(batch.integer("$.files[0].counts.added")).isZero();
        assertThat(batch.integer("$.files[0].counts.updated")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].counts.skipped")).isZero();
        Json activities = getJson("/api/compliance/activities?provider=PLURALSIGHT");
        assertThat(activities.size("$.items")).isEqualTo(1);
        assertThat(activities.decimal("$.items[0].observedHours")).isEqualByComparingTo("2.5");
        assertThat(activities.text("$.items[0].sources[0].outcome")).isEqualTo("CREATED");
        assertThat(activities.text("$.items[0].sources[1].outcome")).isEqualTo("UPDATED");
    }

    @Test
    void sameIfcamRowsFromANewerExtractAreSkipped() throws Exception {
        importAndWait(fixture(Fixtures.IFCAM_FILE));

        String second = importAndWait(csv("20261201_Extract_IFCAM_synthetic.csv", Fixtures.bytes(Fixtures.IFCAM_FILE)));

        Json batch = getJson(IMPORTS + "/" + second);
        assertThat(batch.text("$.files[0].periodEnd")).isEqualTo("2026-12-01");
        assertThat(batch.integer("$.files[0].counts.added")).isZero();
        assertThat(batch.integer("$.files[0].counts.updated")).isZero();
        assertThat(batch.integer("$.files[0].counts.skipped")).isEqualTo(5);
    }

    @Test
    void blankFileIsRejectedAsEmpty() throws Exception {
        String batchId = importAndWait(csv("blank.csv", "\n\n".getBytes(StandardCharsets.UTF_8)));

        assertThat(getJson(IMPORTS + "/" + batchId).text("$.files[0].status")).isEqualTo("REJECTED");
        Json diagnostics = diagnosticsOf(batchId, 0);
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("EMPTY_FILE");
        assertThat(diagnostics.text("$.items[0].outcome")).isEqualTo("FILE_REJECTED");
    }

    @Test
    void brokenQuotingIsRejectedAsUnreadableCsv() throws Exception {
        String batchId = importAndWait(csv("broken.csv", "\"Unique User ID,Content ID\n1,2\n".getBytes(StandardCharsets.UTF_8)));

        assertThat(getJson(IMPORTS + "/" + batchId).text("$.files[0].status")).isEqualTo("REJECTED");
        assertThat(diagnosticsOf(batchId, 0).text("$.items[0].code")).isEqualTo("UNREADABLE_CSV");
    }

    @Test
    void diagnosticsAreOrderedByFilePositionThenRowWithFileLevelFirst() throws Exception {
        MockMultipartFile unnamedPeriod = csv("LinkedIn_export.csv", Fixtures.bytes(Fixtures.LINKEDIN_FILE));

        String batchId = importAndWait(unnamedPeriod, fixture(Fixtures.IFCAM_FILE));

        Json page = getJson(IMPORTS + "/" + batchId + "/diagnostics?size=200");
        List<String> names = page.texts("$.items[*].fileName");
        List<Integer> rows = page.texts("$.items[*].rowNumber").stream()
                .map(row -> row == null ? null : Integer.valueOf(row)).toList();
        int firstFileItems = (int) names.stream().filter("LinkedIn_export.csv"::equals).count();
        assertThat(firstFileItems).isGreaterThan(1).isLessThan(names.size());
        assertThat(names.subList(0, firstFileItems)).containsOnly("LinkedIn_export.csv");
        assertThat(names.subList(firstFileItems, names.size())).containsOnly(Fixtures.IFCAM_FILE);
        Comparator<Integer> nullsFirst = Comparator.nullsFirst(Comparator.naturalOrder());
        assertThat(rows.subList(0, firstFileItems)).isSortedAccordingTo(nullsFirst).first().isNull();
        assertThat(rows.subList(firstFileItems, rows.size())).isSortedAccordingTo(nullsFirst).contains(4);
    }

    @Test
    void processingLogsCarryTheRequestCorrelationId() throws Exception {
        try (LogCapture logs = LogCapture.capture()) {
            MockMultipartHttpServletRequestBuilder request = MockMvcRequestBuilders.multipart(IMPORTS)
                    .header("X-Correlation-Id", CORRELATION_ID).with(training());
            for (MockMultipartFile file : allFixtures()) {
                request.file(file);
            }
            String batchId = json(mockMvc.perform(request).andExpect(status().isAccepted())).text("$.id");
            awaitCompleted(batchId);

            assertThat(logs.withMessage("import.batch.claimed")).hasSize(1);
            assertThat(logs.withMessage("import.file.processed")).hasSize(3);
            assertThat(logs.withMessage("import.batch.completed")).hasSize(1);
            for (String message : List.of("import.batch.claimed", "import.file.processed", "import.batch.completed")) {
                for (ILoggingEvent event : logs.withMessage(message)) {
                    assertThat(LogCapture.correlationId(event)).isEqualTo(CORRELATION_ID);
                }
            }
        }
    }

    @Test
    void failedFileRollsBackAndFailsTheBatchAfterEarlierFilesStayProcessed() throws Exception {
        byte[] randomBytes = new byte[24_000];
        new Random(7).nextBytes(randomBytes);
        String oversizedKey = Base64.getEncoder().withoutPadding().encodeToString(randomBytes);
        MockMultipartFile good = csv("Pluralsight_CourseSummary_202609.csv", pluralsight(pluralsightRow("P1", "1.5")));
        MockMultipartFile bad = csv(Fixtures.PLURALSIGHT_FILE,
                pluralsight(pluralsightRow("P2", "1"), pluralsightRow(oversizedKey, "1")));

        try (LogCapture logs = LogCapture.capture()) {
            String batchId = importWithoutWaiting(good, bad);
            awaitStatus(batchId, "FAILED");

            Json batch = getJson(IMPORTS + "/" + batchId);
            assertThat(batch.isNull("$.failure")).isFalse();
            assertThat(batch.text("$.files[0].status")).isEqualTo("PROCESSED");
            assertThat(batch.text("$.files[1].status")).isEqualTo("PENDING");
            assertThat(batch.integer("$.filesProcessed")).isEqualTo(1);
            assertThat(count("learning_activity")).isEqualTo(1);
            assertThat(count("learning_activity_source_row")).isEqualTo(1);
            assertThat(count("import_diagnostic")).isZero();
            List<ILoggingEvent> failures = logs.withMessage("import.batch.failed");
            assertThat(failures).hasSize(1);
            assertThat(LogCapture.value(failures.getFirst(), "outcome")).isEqualTo("failed");
            assertThat(LogCapture.value(failures.getFirst(), "errorClass")).isEqualTo(batch.text("$.failure"));
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compliance.audit_event WHERE action = 'IMPORT_FAILED'", Integer.class))
                .isEqualTo(1);
    }
}
