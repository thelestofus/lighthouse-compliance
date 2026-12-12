package com.lighthouse.compliance.acceptance.service;

import com.lighthouse.compliance.acceptance.domain.AcceptanceResult;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.CaseRequest;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunRequest;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunView;
import com.lighthouse.compliance.acceptance.entity.AcceptanceCaseKey;
import com.lighthouse.compliance.acceptance.entity.AcceptanceCaseResult;
import com.lighthouse.compliance.acceptance.entity.AcceptanceRun;
import com.lighthouse.compliance.acceptance.repository.AcceptanceCaseResultRepository;
import com.lighthouse.compliance.acceptance.repository.AcceptanceRunRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.service.OperationLog;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AcceptanceRunService {

    private final AcceptanceRunRepository runs;
    private final AcceptanceCaseResultRepository results;
    private final AcceptanceViewMapper mapper;
    private final AuditService audit;
    private final OperationLog operations;
    private final Clock clock;

    @Transactional
    public RunView record(AuthenticatedUser user, RunRequest request) {
        Instant started = operations.start();
        rejectDuplicates(request.cases());
        AcceptanceRun run = runs.save(new AcceptanceRun(request.executedAt(), request.environment(), user.username(), clock.instant()));
        List<AcceptanceCaseResult> stored = results.saveAll(request.cases().stream().map(item -> toResult(run.getId(), item)).toList());
        audit.record(user, "ACCEPTANCE_RUN_RECORDED", "ACCEPTANCE_RUN", run.getId().toString(), "success",
                Map.of("cases", String.valueOf(stored.size()), "environment", run.getEnvironment()));
        operations.success("acceptance.record", run.getId(), stored.size(), started);
        return mapper.view(run, stored);
    }

    @Transactional(readOnly = true)
    public RunView latest() {
        Instant started = operations.start();
        AcceptanceRun run = runs.findFirstByOrderByExecutedAtDescCreatedAtDesc()
                .orElseThrow(() -> ApiException.notFound("No acceptance run has been recorded."));
        RunView view = mapper.view(run, results.findByRunId(run.getId()));
        operations.success("acceptance.latest", run.getId(), view.cases().size(), started);
        return view;
    }

    private static void rejectDuplicates(List<CaseRequest> cases) {
        Set<String> seen = new HashSet<>();
        cases.forEach(item -> {
            if (!seen.add(item.caseId())) {
                throw ApiException.badRequest("Case " + item.caseId() + " appears more than once.");
            }
        });
    }

    private static AcceptanceCaseResult toResult(UUID runId, CaseRequest item) {
        return new AcceptanceCaseResult(new AcceptanceCaseKey(runId, item.caseId()), Objects.requireNonNullElse(item.role(), ""),
                AcceptanceResult.valueOf(item.result()), Objects.requireNonNullElse(item.observed(), ""),
                Objects.requireNonNullElse(item.evidence(), ""));
    }
}
