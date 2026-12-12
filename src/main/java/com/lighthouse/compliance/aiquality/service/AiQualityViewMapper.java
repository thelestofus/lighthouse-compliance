package com.lighthouse.compliance.aiquality.service;

import com.lighthouse.compliance.aiquality.dto.AiQualityViews.Counts;
import com.lighthouse.compliance.aiquality.dto.AiQualityViews.ItemView;
import com.lighthouse.compliance.aiquality.dto.AiQualityViews.RunView;
import com.lighthouse.compliance.aiquality.entity.AiQualityItem;
import com.lighthouse.compliance.aiquality.entity.AiQualityRun;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class AiQualityViewMapper {

    RunView view(AiQualityRun run, List<AiQualityItem> items) {
        List<ItemView> views = items.stream().map(AiQualityViewMapper::itemView).toList();
        return new RunView(run.getId(), run.getExecutedAt(), run.getMode(), run.getEnvironment(), run.getRecordedBy(),
                counts(views), views);
    }

    private static ItemView itemView(AiQualityItem item) {
        return new ItemView(item.getId().position(), item.getRole(), item.getLanguage(), item.getQuestion(), item.getMetric(),
                item.getScope(), item.getExpected(), item.getActual(), item.getMatched(), item.getEvidence());
    }

    private static Counts counts(List<ItemView> items) {
        int matched = (int) items.stream().filter(item -> Boolean.TRUE.equals(item.matched())).count();
        int mismatched = (int) items.stream().filter(item -> Boolean.FALSE.equals(item.matched())).count();
        return new Counts(items.size(), matched, mismatched, items.size() - matched - mismatched);
    }
}
