package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.domain.InvalidScenarioParametersException;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunStats;
import com.lighthouse.compliance.calculation.dto.CalculationViews.ScenarioView;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.CalculationRunRepository;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.web.ApiException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScenarioService {

    private static final String TARGET_TYPE = "SCENARIO";
    private static final long BUSY_RETRY_SECONDS = 10;

    private final ScenarioRepository scenarios;
    private final CalculationRunRepository runs;
    private final JsonDocuments json;
    private final AuditService audit;
    private final SimulationQuota simulationQuota;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ScenarioView> list() {
        List<ScenarioView> views = scenarios.findAllByOrderByCreatedAtAscIdAsc().stream().map(this::view).toList();
        logOperation("scenario.list", null, views.size());
        return views;
    }

    @Transactional(readOnly = true)
    public ScenarioView get(UUID scenarioId) {
        Scenario scenario = scenarios.findById(scenarioId).orElseThrow(ScenarioService::notFound);
        logOperation("scenario.get", scenarioId, 1);
        return view(scenario);
    }

    @Transactional
    public ScenarioView create(AuthenticatedUser user, String name) {
        simulationQuota.requireAvailable();
        Scenario baseline = scenarios.findById(Scenario.BASELINE_ID).orElseThrow(ScenarioService::notFound);
        Scenario created = scenarios.save(Scenario.simulation(name.strip(), baseline.getParameters(), user.username(), clock.instant()));
        audit.record(user, "SCENARIO_CREATED", TARGET_TYPE, created.getId().toString(), "success", Map.of("name", created.getName()));
        logOperation("scenario.create", created.getId(), 1);
        return view(created);
    }

    @Transactional
    public ScenarioView updateParameters(AuthenticatedUser user, UUID scenarioId, ScenarioParameters requested) {
        Scenario scenario = lockSimulation(scenarioId);
        String previous = scenario.getParameters();
        scenario.changeParameters(json.write(validated(requested)), user.username(), clock.instant());
        audit.record(user, "SCENARIO_PARAMETERS_CHANGED", TARGET_TYPE, scenarioId.toString(), "success",
                Map.of("old", previous, "new", scenario.getParameters()));
        logOperation("scenario.parameters", scenarioId, 1);
        return view(scenario);
    }

    @Transactional
    public ScenarioView reset(AuthenticatedUser user, UUID scenarioId) {
        Scenario scenario = lockSimulation(scenarioId);
        String previous = scenario.getParameters();
        scenario.changeParameters(json.write(ScenarioParameters.defaults()), user.username(), clock.instant());
        audit.record(user, "SCENARIO_RESET", TARGET_TYPE, scenarioId.toString(), "success",
                Map.of("old", previous, "new", scenario.getParameters()));
        logOperation("scenario.reset", scenarioId, 1);
        return view(scenario);
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID scenarioId) {
        Scenario scenario = lockSimulation(scenarioId);
        scenarios.delete(scenario);
        audit.record(user, "SCENARIO_DELETED", TARGET_TYPE, scenarioId.toString(), "success", Map.of("name", scenario.getName()));
        logOperation("scenario.delete", scenarioId, 1);
    }

    private Scenario lockSimulation(UUID scenarioId) {
        Scenario scenario = lockWithoutWaiting(scenarioId).orElseThrow(ScenarioService::notFound);
        if (scenario.isBaseline()) {
            throw ApiException.conflict("The baseline scenario cannot be changed.");
        }
        return scenario;
    }

    private Optional<Scenario> lockWithoutWaiting(UUID scenarioId) {
        try {
            return scenarios.lockByIdWithoutWaiting(scenarioId);
        } catch (PessimisticLockingFailureException exception) {
            log.atWarn()
                    .addKeyValue("operation", "scenario.lock")
                    .addKeyValue("outcome", "rate_limited")
                    .addKeyValue("scenarioId", scenarioId)
                    .addKeyValue("errorClass", exception.getClass().getSimpleName())
                    .log("scenario.busy");
            throw ApiException.tooManyRequests("The scenario is being recalculated. Try again shortly.", BUSY_RETRY_SECONDS);
        }
    }

    private ScenarioParameters validated(ScenarioParameters requested) {
        try {
            return requested.validated();
        } catch (InvalidScenarioParametersException exception) {
            throw ApiException.badRequest(exception.getMessage());
        }
    }

    private ScenarioView view(Scenario scenario) {
        CalculationRun currentRun = scenario.getCurrentRunId() == null ? null
                : runs.findById(scenario.getCurrentRunId()).orElse(null);
        return new ScenarioView(scenario.getId(), scenario.getName(), scenario.getKind().name(),
                json.read(scenario.getParameters(), ScenarioParameters.class), scenario.getCurrentRunId(), scenario.getCreatedBy(),
                scenario.getCreatedAt(), scenario.getUpdatedAt(),
                currentRun == null ? null : RunSummaries.of(currentRun, json.read(currentRun.getCounts(), RunStats.class)),
                scenario.getParametersChangedBy(), scenario.getParametersChangedAt());
    }

    private void logOperation(String operation, UUID scenarioId, int count) {
        log.atInfo()
                .addKeyValue("operation", operation)
                .addKeyValue("outcome", "success")
                .addKeyValue("scenarioId", scenarioId)
                .addKeyValue("count", count)
                .log("scenario.operation");
    }

    private static ApiException notFound() {
        return ApiException.notFound("Scenario not found.");
    }
}
