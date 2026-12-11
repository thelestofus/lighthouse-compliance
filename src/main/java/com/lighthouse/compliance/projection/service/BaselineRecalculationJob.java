package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.calculation.service.CalculationService;
import com.lighthouse.compliance.platform.web.CorrelationId;
import com.lighthouse.compliance.projection.entity.RecalculationRequest;
import com.lighthouse.compliance.projection.repository.RecalculationRequestRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BaselineRecalculationJob {

    private final RecalculationRequestRepository requests;
    private final CalculationService calculation;

    @Scheduled(fixedDelayString = "${lighthouse.calculation.debounce:PT5S}")
    public void recalculateWhenRequested() {
        List<RecalculationRequest> pending = requests.findAllByOrderByRequestedAtDescIdDesc();
        if (pending.isEmpty()) {
            return;
        }
        RecalculationRequest latest = pending.get(0);
        MDC.put(CorrelationId.MDC_KEY, latest.getCorrelationId());
        try {
            logTrigger(latest, pending.size());
            calculation.recalculateBaselineAfterImport();
            requests.deleteAll(pending);
        } finally {
            MDC.remove(CorrelationId.MDC_KEY);
        }
    }

    private static void logTrigger(RecalculationRequest latest, int coalesced) {
        log.atInfo()
                .addKeyValue("operation", "calculation.trigger")
                .addKeyValue("outcome", "accepted")
                .addKeyValue("reason", latest.getReason())
                .addKeyValue("eventId", latest.getEventId())
                .addKeyValue("count", coalesced)
                .log("calculation.trigger");
    }
}
