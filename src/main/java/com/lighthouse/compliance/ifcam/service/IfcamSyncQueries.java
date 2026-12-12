package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.ifcam.dto.IfcamViews.ChangeItem;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncDetail;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncSummary;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncChange;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncRun;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncChangeRepository;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncExceptionRepository;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncRunRepository;
import com.lighthouse.compliance.imports.dto.ImportViews.Page;
import com.lighthouse.compliance.platform.storage.FileStorage;
import com.lighthouse.compliance.platform.web.ApiException;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class IfcamSyncQueries {

    private static final int DETAIL_CHANGE_LIMIT = 200;

    private final IfcamSyncRunRepository runs;
    private final IfcamSyncExceptionRepository exceptions;
    private final IfcamSyncChangeRepository changes;
    private final FileStorage storage;
    private final IfcamViewMapper mapper;

    @Transactional(readOnly = true)
    public Page<SyncSummary> list(int page, int size) {
        org.springframework.data.domain.Page<IfcamSyncRun> found = runs.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        logOperation("ifcam.sync.list", found.getNumberOfElements());
        return Page.of(found.map(mapper::summary).getContent(), page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public SyncDetail get(UUID id) {
        IfcamSyncRun run = find(id);
        logOperation("ifcam.sync.get", 1);
        return new SyncDetail(mapper.summary(run),
                changes.findBySyncRunIdOrderByChangeOrderAsc(id, PageRequest.of(0, DETAIL_CHANGE_LIMIT)).stream()
                        .map(mapper::change).toList(),
                exceptions.findBySyncRunIdOrderByExternalIdAscCodeAsc(id).stream().map(mapper::exception).toList());
    }

    @Transactional(readOnly = true)
    public Page<ChangeItem> changes(UUID id, String externalId, String field, int page, int size) {
        find(id);
        org.springframework.data.domain.Page<IfcamSyncChange> found = changes.findFiltered(id, filter(externalId), filter(field),
                PageRequest.of(page, size));
        logOperation("ifcam.sync.changes", found.getNumberOfElements());
        return Page.of(found.map(mapper::changeItem).getContent(), page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public byte[] directory(UUID id) {
        return content(id, IfcamSyncRun::getDirectoryObjectKey);
    }

    @Transactional(readOnly = true)
    public byte[] changeReport(UUID id) {
        return content(id, IfcamSyncRun::getChangeReportObjectKey);
    }

    private byte[] content(UUID id, Function<IfcamSyncRun, String> key) {
        byte[] content = storage.get(key.apply(find(id))).orElseThrow(() -> ApiException.notFound("The file is no longer stored."));
        logOperation("ifcam.sync.download", 1);
        return content;
    }

    private static String filter(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private IfcamSyncRun find(UUID id) {
        return runs.findById(id).orElseThrow(() -> ApiException.notFound("Sync run not found."));
    }

    private void logOperation(String operation, int count) {
        log.atInfo().addKeyValue("operation", operation).addKeyValue("outcome", "success").addKeyValue("count", count)
                .log("ifcam.operation");
    }
}
