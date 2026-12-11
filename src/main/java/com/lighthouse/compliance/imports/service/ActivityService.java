package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.dto.ImportViews;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySummary;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivityView;
import com.lighthouse.compliance.imports.dto.ImportViews.ProviderSummary;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.imports.repository.ActivitySourceRowRepository;
import com.lighthouse.compliance.imports.repository.LearningActivityRepository;
import com.lighthouse.compliance.imports.repository.ProviderSourceTotals;
import com.lighthouse.compliance.imports.repository.SourceRef;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityService {

    private static final Sort BY_PROVIDER_AND_KEY = Sort.by("provider", "naturalKey");

    private final LearningActivityRepository activities;
    private final ActivitySourceRowRepository sourceRows;
    private final ImportViewMapper mapper;

    @Transactional(readOnly = true)
    public ActivitySummary summary() {
        Map<ActivityProvider, ProviderSourceTotals> sourceTotals = sourceRows.summarizeByProvider().stream()
                .collect(Collectors.toMap(ProviderSourceTotals::getProvider, Function.identity()));
        List<ProviderSummary> providers = activities.summarizeByProvider().stream()
                .map(totals -> mapper.providerSummary(totals, Optional.ofNullable(sourceTotals.get(totals.getProvider()))))
                .toList();
        logRead("activity.summary", providers.size());
        return new ActivitySummary(providers);
    }

    @Transactional(readOnly = true)
    public ImportViews.Page<ActivityView> activities(Optional<ActivityProvider> provider, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, BY_PROVIDER_AND_KEY);
        Page<LearningActivity> found = provider.map(value -> activities.findByProvider(value, pageable))
                .orElseGet(() -> activities.findAll(pageable));
        Map<UUID, List<SourceRef>> sources = sourceRows.findSources(found.map(LearningActivity::getId).getContent()).stream()
                .collect(Collectors.groupingBy(SourceRef::getOwnerId));
        List<ActivityView> views = found.map(
                activity -> mapper.activityView(activity, sources.getOrDefault(activity.getId(), List.of()))).getContent();
        logRead("activity.list", views.size());
        return mapper.page(found, views);
    }

    private void logRead(String operation, int count) {
        log.atDebug()
                .addKeyValue("operation", operation)
                .addKeyValue("outcome", "success")
                .addKeyValue("count", count)
                .log("activity.read");
    }
}
