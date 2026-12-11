package com.lighthouse.compliance.ifcam.domain;

import java.util.List;
import java.util.Map;

public record Reconciliation(
        List<DirectoryRow> directory,
        List<FieldChange> changes,
        List<SyncException> exceptions,
        Map<NormalizationKind, Integer> normalization,
        int kept,
        int added,
        int removed,
        int quarantined) {
}
