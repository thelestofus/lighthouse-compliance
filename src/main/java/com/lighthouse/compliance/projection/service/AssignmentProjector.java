package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.projection.entity.AssignmentProjection;
import com.lighthouse.compliance.projection.repository.AssignmentProjectionRepository;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class AssignmentProjector {

    private final AssignmentProjectionRepository assignments;
    private final RecalculationRequests recalculation;
    private final JsonMapper mapper;
    private final Clock clock;

    void project(EventEnvelope envelope) {
        Payload payload = mapper.treeToValue(envelope.payload(), Payload.class);
        AssignmentProjection projection = assignments.findById(payload.assignmentId())
                .orElseGet(() -> new AssignmentProjection(payload.assignmentId()));
        projection.apply(payload.personId(), payload.emailKey(), payload.courseId(), payload.type(), payload.assignedDate(),
                payload.targetDate(), payload.state(), envelope.eventId(), clock.instant());
        assignments.save(projection);
        recalculation.markDirty(envelope);
    }

    private record Payload(String assignmentId, String personId, String emailKey, String courseId, String type,
            LocalDate assignedDate, LocalDate targetDate, String state) {
    }
}
