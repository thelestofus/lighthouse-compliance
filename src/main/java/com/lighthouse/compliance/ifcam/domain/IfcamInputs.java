package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.MovementInput;
import java.util.List;
import java.util.Map;

public record IfcamInputs(
        List<Map<String, String>> previousDirectory,
        List<Map<String, String>> hrRows,
        List<MovementInput> movements,
        List<Map<String, String>> structureRows,
        List<Map<String, String>> piforGroupRows,
        IfcamLineage lineage) {

    public IfcamInputs(List<Map<String, String>> previousDirectory, List<Map<String, String>> hrRows, List<MovementInput> movements,
            List<Map<String, String>> structureRows, List<Map<String, String>> piforGroupRows) {
        this(previousDirectory, hrRows, movements, structureRows, piforGroupRows, IfcamLineage.none());
    }
}
