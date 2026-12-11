package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.spi.ILoggingEvent;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.service.ClaimLostException;
import com.lighthouse.compliance.imports.service.ImportBatchLifecycle;
import com.lighthouse.compliance.imports.service.ImportProcessingService;
import com.lighthouse.compliance.support.LogCapture;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "lighthouse.imports.scheduler.enabled=false")
class ImportClaimIntegrationTest extends AbstractImportIntegrationTest {

    @Autowired
    ImportBatchLifecycle lifecycle;

    @Autowired
    ImportProcessingService processing;

    private String queueFixtures() throws Exception {
        return json(upload(training(), allFixtures()).andExpect(status().isAccepted())).text("$.id");
    }

    private void makeHeartbeatStale() {
        jdbc.update("UPDATE compliance.import_batch SET heartbeat_at = heartbeat_at - interval '10 minutes'");
    }

    private void race(CountDownLatch start, ImportBatch batch) {
        try {
            start.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return;
        }
        processing.process(batch);
    }

    private String batchColumn(String column) {
        return jdbc.queryForObject("SELECT " + column + "::text FROM compliance.import_batch", String.class);
    }

    private int auditEvents(String action) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM compliance.audit_event WHERE action = ?", Integer.class, action);
        return total == null ? 0 : total;
    }

    @Test
    void twoWorkersRacingOnOneBatchCompleteItOnce() throws Exception {
        String batchId = queueFixtures();
        ImportBatch first = lifecycle.claimNext().orElseThrow();
        makeHeartbeatStale();
        ImportBatch second = lifecycle.claimNext().orElseThrow();
        assertThat(second.getClaimToken()).isNotEqualTo(first.getClaimToken());

        try (LogCapture logs = LogCapture.capture(); ExecutorService pool = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            Future<?> firstRun = pool.submit(() -> race(start, first));
            Future<?> secondRun = pool.submit(() -> race(start, second));
            start.countDown();
            firstRun.get();
            secondRun.get();

            assertThat(logs.withMessage("import.batch.claim_lost")).hasSize(1);
            assertThat(logs.withMessage("import.batch.completed")).hasSize(1);
        }

        assertThat(getJson(IMPORTS + "/" + batchId).text("$.status")).isEqualTo("COMPLETED");
        assertThat(auditEvents("IMPORT_COMPLETED")).isEqualTo(1);
        assertThat(count("learning_activity")).isEqualTo(15);
        assertThat(count("learning_activity_source_row")).isEqualTo(15);
        Integer distinctDiagnostics = jdbc.queryForObject(
                "SELECT count(*) FROM (SELECT DISTINCT file_id, row_number, code, column_name FROM compliance.import_diagnostic) d",
                Integer.class);
        assertThat(count("import_diagnostic")).isEqualTo(distinctDiagnostics).isPositive();
    }

    @Test
    void staleBatchIsReclaimedAndFinished() throws Exception {
        String batchId = queueFixtures();
        lifecycle.claimNext().orElseThrow();
        makeHeartbeatStale();

        processing.processNextBatch();

        assertThat(getJson(IMPORTS + "/" + batchId).text("$.status")).isEqualTo("COMPLETED");
        assertThat(batchColumn("claim_attempts")).isEqualTo("2");
        assertThat(count("learning_activity")).isEqualTo(15);
    }

    @Test
    void fourthReclaimFailsTheBatchForGood() throws Exception {
        String batchId = queueFixtures();
        for (int claim = 1; claim <= 4; claim++) {
            lifecycle.claimNext().orElseThrow();
            makeHeartbeatStale();
        }
        assertThat(batchColumn("claim_attempts")).isEqualTo("4");

        processing.processNextBatch();

        assertThat(getJson(IMPORTS + "/" + batchId).text("$.status")).isEqualTo("FAILED");
        assertThat(getJson(IMPORTS + "/" + batchId).text("$.failure")).isEqualTo("MAX_ATTEMPTS");
        assertThat(auditEvents("IMPORT_FAILED")).isEqualTo(1);
        assertThat(lifecycle.claimNext()).isEmpty();
        assertThat(batchColumn("claim_attempts")).isEqualTo("4");
    }

    @Test
    void transitionsWithAnOutdatedTokenAreRefused() throws Exception {
        String batchId = queueFixtures();
        ImportBatch first = lifecycle.claimNext().orElseThrow();
        makeHeartbeatStale();
        lifecycle.claimNext().orElseThrow();
        UUID id = UUID.fromString(batchId);

        assertThatThrownBy(() -> lifecycle.heartbeat(id, first.getClaimToken())).isInstanceOf(ClaimLostException.class);
        assertThatThrownBy(() -> lifecycle.complete(id, first.getClaimToken())).isInstanceOf(ClaimLostException.class);
        assertThatThrownBy(() -> lifecycle.fail(id, first.getClaimToken(), "Boom")).isInstanceOf(ClaimLostException.class);

        assertThat(batchColumn("status")).isEqualTo("RUNNING");
        assertThat(auditEvents("IMPORT_COMPLETED")).isZero();
        assertThat(auditEvents("IMPORT_FAILED")).isZero();
    }

    @Test
    void claimLogCarriesTheBatchCorrelationId() throws Exception {
        upload(training(), fixture("Pluralsight_CourseSummary_202610.csv"));
        jdbc.update("UPDATE compliance.import_batch SET correlation_id = 'claim-corr-12345'");

        try (LogCapture logs = LogCapture.capture()) {
            lifecycle.claimNext().orElseThrow();

            List<ILoggingEvent> claimed = logs.withMessage("import.batch.claimed");
            assertThat(claimed).hasSize(1);
            assertThat(LogCapture.correlationId(claimed.getFirst())).isEqualTo("claim-corr-12345");
        }
    }
}
