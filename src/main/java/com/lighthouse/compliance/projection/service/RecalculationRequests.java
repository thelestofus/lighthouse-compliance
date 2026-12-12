package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.platform.web.CorrelationId;
import com.lighthouse.compliance.projection.entity.RecalculationRequest;
import com.lighthouse.compliance.projection.repository.RecalculationRequestRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RecalculationRequests {

    private final RecalculationRequestRepository requests;
    private final Clock clock;

    void markDirty(EventEnvelope envelope) {
        requests.save(new RecalculationRequest(envelope.eventType(), envelope.eventId(), CorrelationId.current(), clock.instant()));
    }
}
