package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.PiforGroupCodes;
import com.lighthouse.compliance.calculation.domain.PiforGroupResolver;
import com.lighthouse.compliance.calculation.domain.Population;
import com.lighthouse.compliance.calculation.domain.PopulationBuilder;
import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DirectorySynchronizer {

    private static final String BUSINESS_UNIT_COLUMN = "BU KLx 360";
    private static final String STRUCTURE_COLUMN = "Structure Name";

    private final IfcamRules rules;
    private final ScenarioParameters parameters;

    public DirectorySynchronizer(IfcamRules rules, ScenarioParameters parameters) {
        this.rules = rules;
        this.parameters = parameters;
    }

    public Reconciliation synchronize(IfcamInputs inputs) {
        Map<String, String> structures = structures(inputs.structureRows());
        Population population = new PopulationBuilder(parameters.referenceDate(), structures.keySet())
                .build(inputs.hrRows(), inputs.movements());
        NormalizedDirectory previous = new PreviousDirectoryNormalizer(rules.defaultLanguage()).normalize(inputs.previousDirectory());
        HrDirectoryValues hr = new HrDirectoryValues(structures, PiforGroupCodes.of(inputs.piforGroupRows()),
                new PiforGroupResolver(parameters.roleRegexMode()), rules.positionTitleColumn());
        DirectoryReconciler reconciler = new DirectoryReconciler(hr, rules);
        List<Slot> slots = reconciler.reconcile(previous.rows(), population);
        Map<String, String> movements = MovementCauses.byPersonKey(inputs.movements(), population, parameters.referenceDate());
        OriginResolver origins = OriginResolver.of(inputs, previous.rows());
        return new Reconciliation(
                slots.stream().filter(Slot::exported).map(Slot::row).toList(),
                ChangeCalculator.calculate(slots, movements, origins),
                reconciler.exceptions(),
                previous.diagnostics(),
                (int) slots.stream().filter(slot -> slot.exported() && slot.previous().isPresent()).count(),
                (int) slots.stream().filter(slot -> slot.previous().isEmpty()).count(),
                (int) slots.stream().filter(slot -> slot.state() == SlotState.REMOVED).count(),
                reconciler.quarantined());
    }

    private static Map<String, String> structures(List<Map<String, String>> rows) {
        Map<String, String> structures = new LinkedHashMap<>();
        rows.forEach(row -> {
            String unit = row.getOrDefault(BUSINESS_UNIT_COLUMN, "").strip();
            if (!unit.isEmpty()) {
                structures.put(unit, row.getOrDefault(STRUCTURE_COLUMN, "").strip());
            }
        });
        return structures;
    }
}
