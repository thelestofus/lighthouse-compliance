package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.ifcam.domain.ChangeAction;
import com.lighthouse.compliance.ifcam.domain.FieldChange;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

record SyncStatistics(int modifiedRecords, int fieldChanges, Map<String, Integer> changesByField, Map<String, Integer> causes) {

    static SyncStatistics of(List<FieldChange> changes) {
        List<FieldChange> modified = changes.stream().filter(change -> change.action() == ChangeAction.Modified).toList();
        Map<String, Integer> byField = new TreeMap<>();
        modified.forEach(change -> byField.merge(change.field(), 1, Integer::sum));
        Map<String, Integer> causes = new TreeMap<>();
        changes.stream().map(change -> change.externalId() + "|" + change.cause()).distinct()
                .map(key -> key.substring(key.indexOf('|') + 1)).forEach(cause -> causes.merge(cause, 1, Integer::sum));
        int records = (int) modified.stream().map(FieldChange::externalId).distinct().count();
        return new SyncStatistics(records, modified.size(), byField, causes);
    }
}
