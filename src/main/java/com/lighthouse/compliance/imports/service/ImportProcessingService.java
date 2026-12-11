package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.calculation.service.CalculationService;
import com.lighthouse.compliance.imports.domain.ProcessingCounts;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.Elapsed;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportProcessingService {

    private final ImportBatchLifecycle lifecycle;
    private final ImportFileRepository files;
    private final ImportFileProcessor fileProcessor;
    private final CalculationService calculations;
    private final Clock clock;

    public void processNextBatch() {
        lifecycle.claimNext().ifPresent(this::process);
    }

    public void process(ImportBatch batch) {
        MDC.put(CorrelationId.MDC_KEY, batch.getCorrelationId());
        Instant started = clock.instant();
        try {
            processPendingFiles(batch);
            calculations.recalculateBaselineAfterImport();
            lifecycle.complete(batch.getId(), batch.getClaimToken());
            logCompleted(batch, started);
        } catch (ClaimLostException exception) {
            logClaimLost(batch);
        } catch (RuntimeException exception) {
            fail(batch, exception, started);
        } finally {
            MDC.remove(CorrelationId.MDC_KEY);
        }
    }

    private void processPendingFiles(ImportBatch batch) {
        for (ImportFile file : files.findByBatchIdAndStatusOrderByPosition(batch.getId(), FileStatus.PENDING)) {
            fileProcessor.process(file.getId(), batch.getClaimToken());
            lifecycle.heartbeat(batch.getId(), batch.getClaimToken());
        }
    }

    private void fail(ImportBatch batch, RuntimeException exception, Instant started) {
        String errorClass = exception.getClass().getSimpleName();
        try {
            lifecycle.fail(batch.getId(), batch.getClaimToken(), errorClass);
        } catch (ClaimLostException lost) {
            logClaimLost(batch);
            return;
        }
        log.atError()
                .setCause(exception)
                .addKeyValue("operation", "import.process")
                .addKeyValue("outcome", "failed")
                .addKeyValue("batchId", batch.getId())
                .addKeyValue("errorClass", errorClass)
                .addKeyValue("durationMs", Elapsed.millis(clock, started))
                .log("import.batch.failed");
    }

    private void logClaimLost(ImportBatch batch) {
        log.atWarn()
                .addKeyValue("operation", "import.process")
                .addKeyValue("outcome", "rejected")
                .addKeyValue("batchId", batch.getId())
                .addKeyValue("reason", "claim_lost")
                .log("import.batch.claim_lost");
    }

    private void logCompleted(ImportBatch batch, Instant started) {
        List<ImportFile> processed = files.findByBatchIdOrderByPosition(batch.getId());
        ProcessingCounts totals = processed.stream().map(ImportFile::counts).reduce(ProcessingCounts.none(), ProcessingCounts::plus);
        log.atInfo()
                .addKeyValue("operation", "import.process")
                .addKeyValue("outcome", "success")
                .addKeyValue("batchId", batch.getId())
                .addKeyValue("filesTotal", processed.size())
                .addKeyValue("rowsRead", totals.rowsRead())
                .addKeyValue("recordsCreated", totals.created())
                .addKeyValue("recordsUpdated", totals.updated())
                .addKeyValue("recordsUnchanged", totals.unchanged())
                .addKeyValue("rowsRejected", totals.rejected())
                .addKeyValue("rowsWithWarnings", totals.rowsWithWarnings())
                .addKeyValue("durationMs", Elapsed.millis(clock, started))
                .log("import.batch.completed");
    }
}
