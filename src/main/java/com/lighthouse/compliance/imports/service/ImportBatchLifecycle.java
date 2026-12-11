package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.entity.BatchStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ProcessLockRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportBatchLifecycle {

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
        claimable.ifPresent(batch -> claim(batch, now));
        return claimable;
    }

    @Transactional
    public void heartbeat(UUID batchId) {
        require(batchId).heartbeat(clock.instant());
    }

    @Transactional
    public void complete(UUID batchId) {
        require(batchId).complete(clock.instant());
        audit.recordSystem("IMPORT_COMPLETED", TARGET_TYPE, batchId.toString(), "success", Map.of());
    }

    @Transactional
    public void fail(UUID batchId, String errorClass) {
        require(batchId).fail(clock.instant(), errorClass);
        audit.recordSystem("IMPORT_FAILED", TARGET_TYPE, batchId.toString(), "failure", Map.of("errorClass", errorClass));
    }

    private void claim(ImportBatch batch, Instant now) {
        batch.claim(now);
        log.atInfo()
                .addKeyValue("operation", "import.claim")
                .addKeyValue("outcome", "claimed")
                .addKeyValue("batchId", batch.getId())
                .addKeyValue("filesTotal", batch.getFilesTotal())
                .log("import.batch.claimed");
    }

    private ImportBatch require(UUID batchId) {
        return batches.findById(batchId).orElseThrow(() -> new IllegalStateException("Import batch disappeared"));
    }
}
