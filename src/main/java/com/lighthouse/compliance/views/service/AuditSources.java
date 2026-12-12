package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.calculation.repository.CalculationRunRepository;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.platform.audit.AuditEvent;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuditSources {

    private static final String IMPORT_TARGET = "IMPORT_BATCH";
    private static final String CALCULATION_ACTION = "CALCULATION_RUN";
    private static final String RUN_ID = "runId";
    private static final String SOURCE_ROW = "sourceRow";

    private final ImportFileRepository files;
    private final CalculationRunRepository runs;
    private final JsonDocuments json;

    public Function<AuditEvent, AuditSource> resolverFor(List<AuditEvent> events) {
        Map<UUID, List<ImportFile>> filesByBatch = filesByBatch(events);
        Map<UUID, CalculationRun> runsById = runsById(events);
        return event -> sourceOf(event, filesByBatch, runsById);
    }

    private Map<UUID, List<ImportFile>> filesByBatch(List<AuditEvent> events) {
        Set<UUID> batchIds = events.stream().filter(event -> IMPORT_TARGET.equals(event.getTargetType()))
                .map(event -> uuid(event.getTargetId())).flatMap(Optional::stream).collect(Collectors.toSet());
        return batchIds.isEmpty() ? Map.of()
                : files.findByBatchIdInOrderByPosition(batchIds).stream().collect(Collectors.groupingBy(ImportFile::getBatchId));
    }

    private Map<UUID, CalculationRun> runsById(List<AuditEvent> events) {
        Set<UUID> runIds = events.stream().filter(event -> CALCULATION_ACTION.equals(event.getAction()))
                .map(event -> uuid(event.getDetails().get(RUN_ID))).flatMap(Optional::stream).collect(Collectors.toSet());
        return runs.findAllById(runIds).stream().collect(Collectors.toMap(CalculationRun::getId, Function.identity()));
    }

    private AuditSource sourceOf(AuditEvent event, Map<UUID, List<ImportFile>> filesByBatch, Map<UUID, CalculationRun> runsById) {
        String row = event.getDetails().get(SOURCE_ROW);
        if (IMPORT_TARGET.equals(event.getTargetType())) {
            List<ImportFile> batchFiles = uuid(event.getTargetId()).map(id -> filesByBatch.getOrDefault(id, List.of())).orElse(List.of());
            return new AuditSource(joined(batchFiles.stream().map(ImportFile::getOriginalName).toList()), row,
                    joined(batchFiles.stream().map(file -> period(file.getPeriodStart(), file.getPeriodEnd())).toList()));
        }
        Optional<CalculationRun> run = uuid(event.getDetails().get(RUN_ID)).map(runsById::get);
        String period = run.map(found -> json.read(found.getParameters(), ScenarioParameters.class))
                .map(parameters -> period(parameters.reportingStart(), parameters.reportingEnd())).orElse(null);
        return new AuditSource(null, row, period);
    }

    private static Optional<UUID> uuid(String value) {
        try {
            return Optional.ofNullable(value).map(UUID::fromString);
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    private static String period(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return null;
        }
        return start.equals(end) ? start.toString() : start + "/" + end;
    }

    private static String joined(Collection<String> values) {
        Set<String> distinct = new LinkedHashSet<>(values);
        distinct.remove(null);
        return distinct.isEmpty() ? null : String.join(", ", distinct);
    }

    public record AuditSource(String file, String row, String period) {
    }
}
