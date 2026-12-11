package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.ActivityIdentityRepository;
import com.lighthouse.compliance.calculation.repository.FileCount;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UnmatchedCountService {

    private static final List<ResolutionStatus> UNMATCHED = List.of(ResolutionStatus.UNRESOLVED, ResolutionStatus.CONFLICT);

    private final ScenarioRepository scenarios;
    private final ActivityIdentityRepository identities;

    @Transactional(readOnly = true)
    public Optional<Map<UUID, Integer>> byFile(Collection<UUID> fileIds) {
        return scenarios.findById(Scenario.BASELINE_ID).map(Scenario::getCurrentRunId).map(runId -> countByFile(runId, fileIds));
    }

    private Map<UUID, Integer> countByFile(UUID runId, Collection<UUID> fileIds) {
        if (fileIds.isEmpty()) {
            return Map.of();
        }
        return identities.countByFile(runId, UNMATCHED, fileIds).stream()
                .collect(Collectors.toMap(FileCount::getFileId, count -> (int) count.getTotal()));
    }
}
