package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.calculation.service.CalculationInputLoader;
import com.lighthouse.compliance.ifcam.domain.IfcamInputs;
import com.lighthouse.compliance.ifcam.domain.IfcamLineage;
import com.lighthouse.compliance.ifcam.domain.SourceRef;
import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.dto.ImportViews.ActivitySource;
import com.lighthouse.compliance.imports.entity.SourceRecord;
import com.lighthouse.compliance.views.service.Provenances;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IfcamInputLoader {

    private final CalculationInputLoader inputs;
    private final Provenances provenances;

    public IfcamInputs load() {
        List<SourceRecord> previousDirectory = inputs.records(DatasetType.IFCAM_PREVIOUS_DIRECTORY);
        List<SourceRecord> hrRows = inputs.records(DatasetType.HR_EMPLOYEES);
        List<SourceRecord> movementRows = inputs.records(DatasetType.HR_MOVEMENTS);
        IfcamLineage lineage = new IfcamLineage(sources(previousDirectory), sources(hrRows), sources(movementRows));
        return new IfcamInputs(
                values(previousDirectory),
                values(hrRows),
                inputs.movements(movementRows),
                inputs.rows(DatasetType.STRUCTURE_REFERENCE),
                inputs.rows(DatasetType.PIFOR_TARGET_GROUPS),
                lineage);
    }

    private static List<Map<String, String>> values(List<SourceRecord> records) {
        return records.stream().map(SourceRecord::getValues).toList();
    }

    private List<Optional<SourceRef>> sources(List<SourceRecord> records) {
        Map<UUID, ActivitySource> latest = provenances.latestOfRecords(records.stream().map(SourceRecord::getId).toList());
        return records.stream().map(record -> Optional.ofNullable(latest.get(record.getId()))
                .map(source -> new SourceRef(source.fileName(), source.rowNumber()))).toList();
    }
}
