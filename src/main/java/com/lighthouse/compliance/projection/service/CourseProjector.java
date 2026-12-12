package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.projection.entity.CourseProjection;
import com.lighthouse.compliance.projection.repository.CourseProjectionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class CourseProjector {

    private final CourseProjectionRepository courses;
    private final RecalculationRequests recalculation;
    private final JsonMapper mapper;
    private final Clock clock;

    void project(EventEnvelope envelope) {
        Payload payload = mapper.treeToValue(envelope.payload(), Payload.class);
        CourseProjection projection = courses.findById(payload.courseId())
                .orElseGet(() -> new CourseProjection(payload.courseId()));
        projection.apply(payload.title(), payload.provider(), payload.providerContentId(), payload.category(),
                payload.durationHours(), payload.active(), envelope.eventId(), clock.instant());
        courses.save(projection);
        recalculation.markDirty(envelope);
    }

    private record Payload(String courseId, String title, String provider, String providerContentId, String category,
            BigDecimal durationHours, boolean active) {
    }
}
