package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventEnvelope;
import com.lighthouse.compliance.projection.entity.CertificationProjection;
import com.lighthouse.compliance.projection.repository.CertificationProjectionRepository;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class CertificationProjector {

    private final CertificationProjectionRepository certifications;
    private final RecalculationRequests recalculation;
    private final JsonMapper mapper;
    private final Clock clock;

    void project(EventEnvelope envelope) {
        Payload payload = mapper.treeToValue(envelope.payload(), Payload.class);
        CertificationProjection projection = certifications.findById(payload.certificationId())
                .orElseGet(() -> new CertificationProjection(payload.certificationId()));
        projection.apply(payload.personId(), payload.emailKey(), payload.name(), payload.issuer(), payload.obtainedDate(),
                payload.expirationDate(), payload.roleRelevant(), payload.validationState(), payload.renewsCertificationId(),
                payload.validatedOn(), envelope.eventId(), clock.instant());
        certifications.save(projection);
        recalculation.markDirty(envelope);
    }

    private record Payload(String certificationId, String personId, String emailKey, String name, String issuer,
            LocalDate obtainedDate, LocalDate expirationDate, boolean roleRelevant, String validationState,
            String renewsCertificationId, LocalDate validatedOn) {
    }
}
