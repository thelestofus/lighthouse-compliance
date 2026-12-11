package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.UploadedFile;
import com.lighthouse.compliance.imports.dto.ImportViews.BatchView;
import com.lighthouse.compliance.imports.entity.ImportBatch;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.entity.ImportFileContent;
import com.lighthouse.compliance.imports.repository.ImportBatchRepository;
import com.lighthouse.compliance.imports.repository.ImportFileContentRepository;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.Elapsed;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportService {

    private final ImportAdmissionService admission;
    private final ImportBatchRepository batches;
    private final ImportFileRepository files;
    private final ImportFileContentRepository contents;
    private final AuditService audit;
    private final ImportViewMapper mapper;
    private final Clock clock;

    @Transactional
    public BatchView start(AuthenticatedUser user, List<UploadedFile> uploads) {
        Instant started = clock.instant();
        admission.admit(user, uploads);
        ImportBatch batch = batches.saveAndFlush(ImportBatch.queued(user, CorrelationId.current(), uploads.size(), started));
        List<ImportFile> stored = storeFiles(batch, uploads);
        audit.record(user, "IMPORT_REQUESTED", "IMPORT_BATCH", batch.getId().toString(), "success",
                Map.of("filesTotal", String.valueOf(uploads.size())));
        log.atInfo()
                .addKeyValue("operation", "import.start")
                .addKeyValue("outcome", "accepted")
                .addKeyValue("batchId", batch.getId())
                .addKeyValue("filesTotal", uploads.size())
                .addKeyValue("durationMs", Elapsed.millis(clock, started))
                .log("import.batch.accepted");
        return mapper.batchView(batch, stored, Map.of(), Optional.empty());
    }

    private List<ImportFile> storeFiles(ImportBatch batch, List<UploadedFile> uploads) {
        List<ImportFile> pending = IntStream.range(0, uploads.size())
                .mapToObj(index -> ImportFile.pending(batch.getId(), index + 1, uploads.get(index)))
                .toList();
        List<ImportFile> stored = files.saveAllAndFlush(pending);
        contents.saveAll(IntStream.range(0, uploads.size())
                .mapToObj(index -> new ImportFileContent(stored.get(index).getId(), uploads.get(index).content()))
                .toList());
        return stored;
    }
}
