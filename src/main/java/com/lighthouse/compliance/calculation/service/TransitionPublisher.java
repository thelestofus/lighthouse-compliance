package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.ComplianceStatus;
import com.lighthouse.compliance.calculation.domain.EvaluatedObligation;
import com.lighthouse.compliance.calculation.entity.ObligationResult;
import com.lighthouse.compliance.calculation.repository.ObligationResultRepository;
import com.lighthouse.compliance.platform.messaging.EventPublisher;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class TransitionPublisher {

    private static final String EVENT_TYPE = "compliance.obligation.transitioned";
    private static final Set<ComplianceStatus> WORSE = EnumSet.of(ComplianceStatus.AT_RISK, ComplianceStatus.NON_COMPLIANT);

    private final ObligationResultRepository obligationResults;
    private final EventPublisher events;

    void publish(UUID runId, UUID previousRunId, List<EvaluatedObligation> obligations, Map<String, UUID> personIds) {
        Map<String, ComplianceStatus> previous = obligationResults.findByRunId(previousRunId).stream()
                .collect(Collectors.toMap(TransitionPublisher::key, ObligationResult::getComplianceStatus));
        for (EvaluatedObligation obligation : obligations) {
            UUID personId = personIds.get(obligation.obligation().personKey());
            ComplianceStatus before = previous.get(personId + "|" + obligation.obligation().courseId());
            if (before != null && before != obligation.complianceStatus() && WORSE.contains(obligation.complianceStatus())) {
                events.publish(EVENT_TYPE, new Payload(runId, personId, obligation.obligation().courseId(), before,
                        obligation.complianceStatus(), obligation.obligation().deadline()));
            }
        }
    }

    private static String key(ObligationResult result) {
        return result.getPersonId() + "|" + result.getCourseId();
    }

    private record Payload(UUID runId, UUID personId, String courseId, ComplianceStatus from, ComplianceStatus to,
            LocalDate deadline) {
    }
}
