package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.ifcam.dto.IfcamViews.ChangeItem;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.ChangeView;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.Downloads;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.ExceptionView;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncSummary;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncChange;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncException;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncRun;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IfcamViewMapper {

    private static final String BASE = "/api/compliance/ifcam/syncs/";

    private final JsonDocuments json;

    public SyncSummary summary(IfcamSyncRun run) {
        String base = BASE + run.getId();
        return new SyncSummary(run.getId(), run.getScenarioId(), run.getReferenceDate(), run.getStatus(), run.getKept(),
                run.getAdded(), run.getRemoved(), run.getExceptions(), run.getFieldChanges(), run.getQuarantined(),
                run.getModifiedRecords(), counts(run.getChangesByField()), counts(run.getCauses()), counts(run.getNormalization()),
                new Downloads(base + "/directory.csv", base + "/change-report.csv"), run.getCreatedBy(), run.getCreatedAt());
    }

    public ChangeView change(IfcamSyncChange change) {
        return new ChangeView(change.getExternalId(), change.getAction(), change.getField(), change.getBeforeValue(),
                change.getAfterValue(), change.getCause());
    }

    public ChangeItem changeItem(IfcamSyncChange change) {
        return new ChangeItem(change.getChangeOrder(), change.getExternalId(), change.getAction(), change.getField(),
                change.getBeforeValue(), change.getAfterValue(), change.getCause(), change.getMovementId(), change.getSourceFile(),
                change.getSourceRow());
    }

    public ExceptionView exception(IfcamSyncException exception) {
        return new ExceptionView(exception.getExternalId(), exception.getCode(), exception.getField(), exception.getDetail());
    }

    private Map<String, Integer> counts(String text) {
        return json.read(text, CountMap.class).values();
    }
}
