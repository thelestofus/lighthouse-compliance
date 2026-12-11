package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.entity.BatchStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ProcessLockRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportBatchLifecycle {

    static final String MAX_ATTEMPTS = "MAX_ATTEMPTS";
    private static final String TARGET_TYPE = "IMPORT_BATCH";

    private final ImportBatchRepository batches;
    private final ProcessLockRepository locks;
    private final AuditService audit;
    private final ImportProperties properties;
    private final Clock clock;

    @Transactional
    public Optional<ImportBatch> claimNext() {
        locks.lockClaim();
        Instant now = clock.instant();
        Instant staleBefore = now.minus(properties.staleAfter());
        if (batches.existsByStatusAndHeartbeatAtGreaterThanEqual(BatchStatus.RUNNING, staleBefore)) {
            return Optional.empty();
        }
        Optional<ImportBatch> claimable = batches.lockOldestClaimable(staleBefore);
        if (claimable.filter(ImportBatch::reclaimsExhausted).isPresent()) {
            giveUp(claimable.get(), now);
            return Optional.empty();
        }
        claimable.ifPresent(batch -> claim(batch, now));
        return claimable;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void heartbeat(UUID batchId, UUID claimToken) {
        owned(batchId, claimToken).heartbeat(clock.instant());
    }

    @Transactional
    public void complete(UUID batchId, UUID claimToken) {
        owned(batchId, claimToken).complete(clock.instant());
        audit.recordSystem("IMPORT_COMPLETED", TARGET_TYPE, batchId.toString(), "success", Map.of());
    }

    @Transactional
    public void fail(UUID batchId, UUID claimToken, String errorClass) {
        owned(batchId, claimToken).fail(clock.instant(), errorClass);
        recordFailure(batchId, errorClass);
    }

    private void claim(ImportBatch batch, Instant now) {
        batch.claim(now, UUID.randomUUID());
        try (MDC.MDCCloseable ignored = MDC.putCloseable(CorrelationId.MDC_KEY, batch.getCorrelationId())) {
            log.atInfo()
                    .addKeyValue("operation", "import.claim")
                    .addKeyValue("outcome", "claimed")
                    .addKeyValue("batchId", batch.getId())
                    .addKeyValue("filesTotal", batch.getFilesTotal())
                    .addKeyValue("attempt", batch.getClaimAttempts())
                    .log("import.batch.claimed");
        }
    }

    private void giveUp(ImportBatch batch, Instant now) {
        batch.fail(now, MAX_ATTEMPTS);
        recordFailure(batch.getId(), MAX_ATTEMPTS);
        try (MDC.MDCCloseable ignored = MDC.putCloseable(CorrelationId.MDC_KEY, batch.getCorrelationId())) {
            log.atError()
                    .addKeyValue("operation", "import.claim")
                    .addKeyValue("outcome", "failed")
                    .addKeyValue("batchId", batch.getId())
                    .addKeyValue("attempt", batch.getClaimAttempts())
                    .addKeyValue("reason", MAX_ATTEMPTS)
                    .log("import.batch.failed");
        }
    }

    private void recordFailure(UUID batchId, String errorClass) {
        audit.recordSystem("IMPORT_FAILED", TARGET_TYPE, batchId.toString(), "failure", Map.of("errorClass", errorClass));
    }

    private ImportBatch owned(UUID batchId, UUID claimToken) {
        ImportBatch batch = batches.lockById(batchId).orElseThrow(() -> new IllegalStateException("Import batch disappeared"));
        if (!batch.ownedBy(claimToken)) {
            throw new ClaimLostException(batchId);
        }
        return batch;
    }
}
