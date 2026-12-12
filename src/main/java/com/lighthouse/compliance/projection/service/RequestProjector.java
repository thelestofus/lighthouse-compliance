package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.projection.entity.RequestProjection;
import com.lighthouse.compliance.projection.repository.RequestProjectionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class RequestProjector {

    private final RequestProjectionRepository requests;
    private final RecalculationRequests recalculation;
    private final JsonMapper mapper;
    private final Clock clock;

    void project(EventEnvelope envelope) {
        Payload payload = mapper.treeToValue(envelope.payload(), Payload.class);
        RequestProjection projection = requests.findById(payload.requestId())
                .orElseGet(() -> new RequestProjection(payload.requestId()));
        projection.apply(payload.personId(), payload.courseId(), payload.certificationId(), payload.requestDate(), payload.costEur(),
                payload.paid(), payload.state(), payload.stage(), envelope.eventId(), clock.instant());
        requests.save(projection);
        recalculation.markDirty(envelope);
    }

    private record Payload(String requestId, String personId, String courseId, String certificationId, LocalDate requestDate, BigDecimal costEur,
            boolean paid, String state, String stage) {
    }
}
