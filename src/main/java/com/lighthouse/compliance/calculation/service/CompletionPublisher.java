package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.CourseCompletion;
import com.lighthouse.compliance.calculation.entity.PublishedCompletion;
import com.lighthouse.compliance.calculation.repository.PublishedCompletionRepository;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CompletionPublisher {

    private static final String EVENT_TYPE = "compliance.course.completed";
    private static final int LOOKUP_CHUNK = 1000;

    private final PublishedCompletionRepository published;
    private final EventPublisher events;
    private final Clock clock;

    void publishNew(List<CourseCompletion> completions, Map<String, UUID> personIds) {
        Set<UUID> already = alreadyPublished(completions);
        Instant now = clock.instant();
        List<CourseCompletion> fresh = completions.stream().filter(completion -> !already.contains(completion.activityId())).toList();
        published.saveAllAndFlush(fresh.stream().map(completion -> new PublishedCompletion(completion.activityId(), now)).toList());
        fresh.forEach(completion -> events.publish(EVENT_TYPE, payload(completion, personIds)));
    }

    private Set<UUID> alreadyPublished(List<CourseCompletion> completions) {
        List<UUID> ids = completions.stream().map(CourseCompletion::activityId).toList();
        return IntStream.iterate(0, from -> from < ids.size(), from -> from + LOOKUP_CHUNK)
                .boxed()
                .flatMap(from -> published.findAllById(ids.subList(from, Math.min(ids.size(), from + LOOKUP_CHUNK))).stream())
                .map(PublishedCompletion::getActivityId)
                .collect(Collectors.toSet());
    }

    private static Payload payload(CourseCompletion completion, Map<String, UUID> personIds) {
        return new Payload(personIds.get(completion.personKey()), completion.personKey(), completion.courseId(),
                completion.completedOn(), completion.activityId());
    }

    private record Payload(UUID personId, String emailKey, String courseId, LocalDate completedOn, UUID activityId) {
    }
}
