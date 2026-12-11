package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.AcceptedRow;
import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.domain.NormalizedActivity;
import com.lighthouse.compliance.imports.entity.ActivitySourceRow;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.imports.entity.SourceOutcome;
import com.lighthouse.compliance.imports.repository.ActivitySourceRowRepository;
import com.lighthouse.compliance.imports.repository.LearningActivityRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ActivityImporter {

    private static final int KEY_CHUNK_SIZE = 1000;

    private final LearningActivityRepository activities;
    private final ActivitySourceRowRepository sourceRows;
    private final ActivityLinkPublisher links;
    private final Clock clock;

    UpsertResult importRows(UUID fileId, ActivityProvider provider, List<AcceptedRow> rows, RowHeartbeat heartbeat) {
        Map<String, LearningActivity> existing = loadExisting(provider, rows);
        Instant now = clock.instant();
        List<AppliedRow> applied = rows.stream()
                .map(row -> applyRow(fileId, row, existing.get(row.activity().naturalKey()), now, heartbeat))
                .toList();
        activities.saveAllAndFlush(applied.stream().map(AppliedRow::activity).toList());
        links.publish(applied.stream().filter(row -> row.outcome() != SourceOutcome.UNCHANGED).map(AppliedRow::activity).toList());
        sourceRows.saveAll(applied.stream()
                .map(row -> new ActivitySourceRow(fileId, row.rowNumber(), row.activity().getId(), row.outcome()))
                .toList());
        return new UpsertResult(count(applied, SourceOutcome.CREATED), count(applied, SourceOutcome.UPDATED),
                count(applied, SourceOutcome.UNCHANGED));
    }

    private Map<String, LearningActivity> loadExisting(ActivityProvider provider, List<AcceptedRow> rows) {
        List<String> keys = rows.stream().map(row -> row.activity().naturalKey()).toList();
        Map<String, LearningActivity> existing = new HashMap<>();
        for (int from = 0; from < keys.size(); from += KEY_CHUNK_SIZE) {
            List<String> chunk = keys.subList(from, Math.min(from + KEY_CHUNK_SIZE, keys.size()));
            activities.findByProviderAndNaturalKeyIn(provider, chunk)
                    .forEach(activity -> existing.put(activity.getNaturalKey(), activity));
        }
        return existing;
    }

    private AppliedRow applyRow(UUID fileId, AcceptedRow row, LearningActivity current, Instant now,
            RowHeartbeat heartbeat) {
        heartbeat.rowProcessed();
        NormalizedActivity incoming = row.activity();
        if (current == null) {
            return new AppliedRow(row.rowNumber(), LearningActivity.create(incoming, fileId, row.rowNumber(), now),
                    SourceOutcome.CREATED);
        }
        if (current.getContentHash().equals(incoming.contentHash())) {
            return new AppliedRow(row.rowNumber(), current, SourceOutcome.UNCHANGED);
        }
        current.apply(incoming, fileId, row.rowNumber(), now);
        return new AppliedRow(row.rowNumber(), current, SourceOutcome.UPDATED);
    }

    private static int count(List<AppliedRow> applied, SourceOutcome outcome) {
        return (int) applied.stream().filter(row -> row.outcome() == outcome).count();
    }

    private record AppliedRow(int rowNumber, LearningActivity activity, SourceOutcome outcome) {
    }
}
