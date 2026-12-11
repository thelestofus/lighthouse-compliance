package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.calculation.service.CalculationInputLoader;
import com.lighthouse.compliance.ifcam.domain.IfcamInputs;
import com.lighthouse.compliance.imports.domain.DatasetType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IfcamInputLoader {

    private final CalculationInputLoader inputs;

    public IfcamInputs load() {
        return new IfcamInputs(
                inputs.rows(DatasetType.IFCAM_PREVIOUS_DIRECTORY),
                inputs.rows(DatasetType.HR_EMPLOYEES),
                inputs.movements(),
                inputs.rows(DatasetType.STRUCTURE_REFERENCE),
                inputs.rows(DatasetType.PIFOR_TARGET_GROUPS));
    }
}
