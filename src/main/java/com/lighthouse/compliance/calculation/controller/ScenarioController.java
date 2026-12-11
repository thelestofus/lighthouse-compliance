package com.lighthouse.compliance.calculation.controller;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.dto.CalculationViews.CreateScenarioRequest;
import com.lighthouse.compliance.calculation.dto.CalculationViews.RunSummary;
import com.lighthouse.compliance.calculation.dto.CalculationViews.ScenarioView;
import com.lighthouse.compliance.calculation.service.CalculationService;
import com.lighthouse.compliance.calculation.service.ScenarioService;
import com.lighthouse.compliance.platform.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/scenarios")
@PreAuthorize("hasRole('TRAINING')")
public class ScenarioController {

    private final ScenarioService scenarios;
    private final CalculationService calculations;
    private final CurrentUser currentUser;

    @GetMapping
    List<ScenarioView> list() {
        return scenarios.list();
    }

    @PostMapping
    ResponseEntity<ScenarioView> create(@Valid @RequestBody CreateScenarioRequest request) {
        ScenarioView created = scenarios.create(currentUser.require(), request.name());
        return ResponseEntity.created(URI.create("/api/compliance/scenarios/" + created.id())).body(created);
    }

    @GetMapping("/{scenarioId}")
    ScenarioView get(@PathVariable UUID scenarioId) {
        return scenarios.get(scenarioId);
    }

    @PutMapping("/{scenarioId}/parameters")
    ScenarioView updateParameters(@PathVariable UUID scenarioId, @RequestBody ScenarioParameters parameters) {
        return scenarios.updateParameters(currentUser.require(), scenarioId, parameters);
    }

    @PostMapping("/{scenarioId}/reset")
    ScenarioView reset(@PathVariable UUID scenarioId) {
        return scenarios.reset(currentUser.require(), scenarioId);
    }

    @PostMapping("/{scenarioId}/recalculate")
    RunSummary recalculate(@PathVariable UUID scenarioId) {
        return calculations.recalculate(currentUser.require(), scenarioId);
    }

    @DeleteMapping("/{scenarioId}")
    ResponseEntity<Void> delete(@PathVariable UUID scenarioId) {
        scenarios.delete(currentUser.require(), scenarioId);
        return ResponseEntity.noContent().build();
    }
}
