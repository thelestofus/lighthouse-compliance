package com.lighthouse.compliance.aiquality.service;

import com.lighthouse.compliance.aiquality.dto.AiQualityViews.ItemRequest;
import com.lighthouse.compliance.aiquality.dto.AiQualityViews.RunRequest;
import com.lighthouse.compliance.aiquality.dto.AiQualityViews.RunView;
import com.lighthouse.compliance.aiquality.entity.AiQualityItem;
import com.lighthouse.compliance.aiquality.entity.AiQualityItemKey;
import com.lighthouse.compliance.aiquality.entity.AiQualityRun;
import com.lighthouse.compliance.aiquality.repository.AiQualityItemRepository;
import com.lighthouse.compliance.aiquality.repository.AiQualityRunRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.service.OperationLog;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AiQualityRunService {

    private final AiQualityRunRepository runs;
    private final AiQualityItemRepository items;
    private final AiQualityViewMapper mapper;
    private final AuditService audit;
    private final OperationLog operations;
    private final Clock clock;

    @Transactional
    public RunView record(AuthenticatedUser user, RunRequest request) {
        Instant started = operations.start();
        AiQualityRun run = runs.save(new AiQualityRun(request.executedAt(), request.mode(), request.environment(),
                user.username(), clock.instant()));
        List<AiQualityItem> stored = items.saveAll(IntStream.range(0, request.items().size())
                .mapToObj(position -> toItem(run.getId(), position, request.items().get(position))).toList());
        audit.record(user, "AI_QUALITY_RUN_RECORDED", "AI_QUALITY_RUN", run.getId().toString(), "success",
                Map.of("items", String.valueOf(stored.size()), "mode", run.getMode()));
        operations.success("aiquality.record", run.getId(), stored.size(), started);
        return mapper.view(run, stored);
    }

    @Transactional(readOnly = true)
    public RunView latest() {
        Instant started = operations.start();
        AiQualityRun run = runs.findFirstByOrderByExecutedAtDescCreatedAtDesc()
                .orElseThrow(() -> ApiException.notFound("No AI quality run has been recorded."));
        RunView view = mapper.view(run, items.findByRunIdInOrder(run.getId()));
        operations.success("aiquality.latest", run.getId(), view.items().size(), started);
        return view;
    }

    private static AiQualityItem toItem(UUID runId, int position, ItemRequest item) {
        return AiQualityItem.builder()
                .id(new AiQualityItemKey(runId, position))
                .role(text(item.role()))
                .language(text(item.language()))
                .question(item.question())
                .metric(text(item.metric()))
                .scope(text(item.scope()))
                .expected(text(item.expected()))
                .actual(text(item.actual()))
                .matched(item.matched())
                .evidence(text(item.evidence()))
                .build();
    }

    private static String text(String value) {
        return Objects.requireNonNullElse(value, "");
    }
}
