package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.UploadedFile;
import com.lighthouse.compliance.imports.entity.BatchStatus;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ProcessLockRepository;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportAdmissionService {

    private static final long PENDING_RETRY_SECONDS = 30;

    private final ImportProperties properties;
    private final ImportBatchRepository batches;
    private final ProcessLockRepository locks;
    private final Clock clock;

    public void admit(AuthenticatedUser user, List<UploadedFile> files) {
        validate(files);
        locks.lockAdmission();
        enforceUserWindow(user);
        enforcePendingLimit();
    }

    private void validate(List<UploadedFile> files) {
        if (files.isEmpty()) {
            throw invalid("no_files", ApiException.badRequest("At least one file is required."));
        }
        if (files.size() > properties.maxFilesPerBatch()) {
            throw invalid("too_many_files",
                    ApiException.badRequest("A batch accepts at most " + properties.maxFilesPerBatch() + " files."));
        }
        if (files.stream().anyMatch(file -> file.content().length == 0)) {
            throw invalid("empty_file", ApiException.badRequest("Empty files are not accepted."));
        }
        if (files.stream().anyMatch(file -> file.content().length > properties.maxFileSize().toBytes())) {
            throw invalid("file_too_large",
                    ApiException.payloadTooLarge("A file exceeds the size limit of " + properties.maxFileSize() + "."));
        }
    }

    private void enforceUserWindow(AuthenticatedUser user) {
        Instant windowStart = clock.instant().minus(properties.userWindow());
        if (batches.countByRequestedBySubjectAndCreatedAtAfter(user.subject(), windowStart) < properties.maxBatchesPerUser()) {
            return;
        }
        long retryAfter = batches.findFirstByRequestedBySubjectAndCreatedAtAfterOrderByCreatedAtAsc(user.subject(), windowStart)
                .map(ImportBatch::getCreatedAt)
                .map(this::secondsUntilLeavesWindow)
                .orElse(1L);
        refuse("per_user_window", retryAfter, "Too many imports were started recently. Try again later.");
    }

    private void enforcePendingLimit() {
        long pending = batches.countByStatusIn(List.of(BatchStatus.QUEUED, BatchStatus.RUNNING));
        if (pending >= properties.maxPendingBatches()) {
            refuse("pending_batches", PENDING_RETRY_SECONDS, "Too many imports are waiting to be processed. Try again later.");
        }
    }

    private long secondsUntilLeavesWindow(Instant oldestCreatedAt) {
        Duration remaining = Duration.between(clock.instant(), oldestCreatedAt.plus(properties.userWindow()));
        return Math.max(1, Math.ceilDiv(remaining.toMillis(), 1000));
    }

    private ApiException invalid(String reason, ApiException exception) {
        log.atWarn()
                .addKeyValue("operation", "import.start")
                .addKeyValue("outcome", "rejected")
                .addKeyValue("reason", reason)
                .addKeyValue("errorClass", exception.getClass().getSimpleName())
                .log("import.batch.rejected");
        return exception;
    }

    private void refuse(String limit, long retryAfterSeconds, String detail) {
        log.atWarn()
                .addKeyValue("operation", "import.start")
                .addKeyValue("outcome", "rate_limited")
                .addKeyValue("limit", limit)
                .addKeyValue("retryAfterSeconds", retryAfterSeconds)
                .log("import.batch.rejected");
        throw ApiException.tooManyRequests(detail, retryAfterSeconds);
    }
}
