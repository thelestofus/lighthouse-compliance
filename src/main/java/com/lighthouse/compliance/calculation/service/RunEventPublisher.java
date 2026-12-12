package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.CalculationResult;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.imports.service.DatasetEventPublisher;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RunEventPublisher {

    private final PeopleUpdatedPublisher people;
    private final DatasetEventPublisher datasets;
    private final CompletionPublisher completions;
    private final TransitionPublisher transitions;

    void publish(UUID runId, Optional<UUID> previousRunId, ScenarioParameters parameters, CalculationResult result,
            Map<String, UUID> personIds) {
        people.publish(runId, parameters.referenceDate(), result.people(), personIds);
        datasets.publishPending();
        completions.publishNew(result.completions(), personIds);
        previousRunId.ifPresent(previous -> transitions.publish(runId, previous, result.obligations(), personIds));
    }
}
