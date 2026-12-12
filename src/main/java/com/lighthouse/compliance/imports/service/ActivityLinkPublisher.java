package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ActivityLinkPublisher {

    private static final String EVENT_TYPE = "compliance.request.activity-linked";

    private final EventPublisher events;

    void publish(List<LearningActivity> activities) {
        activities.stream()
                .filter(activity -> activity.getRequestId() != null && !activity.getRequestId().isBlank())
                .forEach(activity -> events.publish(EVENT_TYPE, payload(activity)));
    }

    private static Payload payload(LearningActivity activity) {
        return new Payload(activity.getRequestId(), activity.getId(), activity.getProvider(), activity.isCompleted(),
                activity.getProgressPercent(), activity.getObservedHours(), activity.getActivityDate());
    }

    private record Payload(String requestId, UUID activityId, ActivityProvider provider, boolean completed,
            BigDecimal progressPercent, BigDecimal observedHours, LocalDate activityDate) {
    }
}
