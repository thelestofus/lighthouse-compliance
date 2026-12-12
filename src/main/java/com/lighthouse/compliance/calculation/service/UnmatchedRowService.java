package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.ActivityIdentityRepository;
import com.lighthouse.compliance.calculation.repository.FileCount;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.calculation.repository.UnmatchedSourceRow;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UnmatchedRowService {

    private static final List<ResolutionStatus> UNMATCHED = List.of(ResolutionStatus.UNRESOLVED, ResolutionStatus.CONFLICT);

    private final ScenarioRepository scenarios;
    private final ActivityIdentityRepository identities;

    @Transactional(readOnly = true)
    public Optional<Map<UUID, Integer>> byFile(Collection<UUID> fileIds) {
        return baselineRun().map(runId -> countByFile(runId, fileIds));
    }

    @Transactional(readOnly = true)
    public Page<UnmatchedSourceRow> rows(Collection<UUID> fileIds, Pageable pageable) {
        if (fileIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return baselineRun().map(runId -> identities.findUnmatchedRows(runId, UNMATCHED, fileIds, pageable))
                .orElseGet(() -> Page.empty(pageable));
    }

    private Optional<UUID> baselineRun() {
        return scenarios.findById(Scenario.BASELINE_ID).map(Scenario::getCurrentRunId);
    }

    private Map<UUID, Integer> countByFile(UUID runId, Collection<UUID> fileIds) {
        if (fileIds.isEmpty()) {
            return Map.of();
        }
        return identities.countByFile(runId, UNMATCHED, fileIds).stream()
                .collect(Collectors.toMap(FileCount::getFileId, count -> (int) count.getTotal()));
    }
}
