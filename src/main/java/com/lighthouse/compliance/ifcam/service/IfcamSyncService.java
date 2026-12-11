package com.lighthouse.compliance.ifcam.service;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.ifcam.domain.ChangeReportCsv;
import com.lighthouse.compliance.ifcam.domain.DirectoryCsv;
import com.lighthouse.compliance.ifcam.domain.DirectorySynchronizer;
import com.lighthouse.compliance.ifcam.domain.FieldChange;
import com.lighthouse.compliance.ifcam.domain.IfcamRules;
import com.lighthouse.compliance.ifcam.domain.Reconciliation;
import com.lighthouse.compliance.ifcam.dto.IfcamViews.SyncSummary;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncChange;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncException;
import com.lighthouse.compliance.ifcam.entity.IfcamSyncRun;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncChangeRepository;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncExceptionRepository;
import com.lighthouse.compliance.ifcam.repository.IfcamSyncRunRepository;
import com.lighthouse.compliance.imports.domain.Sha256;
import com.lighthouse.compliance.platform.audit.AuditService;
import com.lighthouse.compliance.platform.persistence.JsonDocuments;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.storage.FileStorage;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.platform.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.TreeMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class IfcamSyncService {

    static final int DETAIL_CHANGE_LIMIT = 200;
    private static final String CSV = "text/csv";

    private final ScenarioRepository scenarios;
    private final IfcamSyncRunRepository runs;
    private final IfcamSyncExceptionRepository exceptions;
    private final IfcamSyncChangeRepository changes;
    private final IfcamInputLoader inputs;
    private final IfcamRules rules;
    private final FileStorage storage;
    private final IfcamViewMapper mapper;
    private final JsonDocuments json;
    private final AuditService audit;
    private final Clock clock;

    @Transactional
    public SyncSummary run(AuthenticatedUser user, UUID requestedScenarioId) {
        Instant started = clock.instant();
        UUID scenarioId = requestedScenarioId == null ? Scenario.BASELINE_ID : requestedScenarioId;
        Scenario scenario = scenarios.findById(scenarioId).orElseThrow(() -> ApiException.notFound("Scenario not found."));
        ScenarioParameters parameters = json.read(scenario.getParameters(), ScenarioParameters.class);
        Reconciliation result = new DirectorySynchronizer(rules, parameters).synchronize(inputs.load());
        IfcamSyncRun run = runs.save(toRun(user, scenario, parameters, result));
        saveDetails(run.getId(), result);
        audit.record(user, "IFCAM_SYNC_RUN", "SCENARIO", scenarioId.toString(), "success",
                Map.of("syncId", run.getId().toString(), "fieldChanges", String.valueOf(run.getFieldChanges())));
        logCompleted(run, started);
        return mapper.summary(run);
    }

    private IfcamSyncRun toRun(AuthenticatedUser user, Scenario scenario, ScenarioParameters parameters, Reconciliation result) {
        byte[] directory = DirectoryCsv.write(result.directory());
        byte[] report = ChangeReportCsv.write(result.changes());
        String directoryHash = Sha256.hex(directory);
        String reportHash = Sha256.hex(report);
        String directoryKey = "ifcam/directory/" + directoryHash + ".csv";
        String reportKey = "ifcam/change-report/" + reportHash + ".csv";
        storage.put(directoryKey, directory, CSV);
        storage.put(reportKey, report, CSV);
        SyncStatistics statistics = SyncStatistics.of(result.changes());
        return IfcamSyncRun.builder()
                .scenarioId(scenario.getId())
                .calculationRunId(scenario.getCurrentRunId())
                .referenceDate(parameters.referenceDate())
                .kept(result.kept())
                .added(result.added())
                .removed(result.removed())
                .modifiedRecords(statistics.modifiedRecords())
                .fieldChanges(statistics.fieldChanges())
                .exceptions(result.exceptions().size())
                .quarantined(result.quarantined())
                .directorySha256(directoryHash)
                .changeReportSha256(reportHash)
                .directoryObjectKey(directoryKey)
                .changeReportObjectKey(reportKey)
                .changesByField(json.write(new CountMap(statistics.changesByField())))
                .causes(json.write(new CountMap(statistics.causes())))
                .normalization(json.write(new CountMap(normalization(result))))
                .createdBy(user.username())
                .createdAt(clock.instant())
                .correlationId(CorrelationId.current())
                .build();
    }

    private static Map<String, Integer> normalization(Reconciliation result) {
        Map<String, Integer> counts = new TreeMap<>();
        result.normalization().forEach((kind, count) -> counts.put(kind.name(), count));
        return counts;
    }

    private void saveDetails(UUID runId, Reconciliation result) {
        exceptions.saveAll(result.exceptions().stream()
                .map(item -> new IfcamSyncException(runId, item.externalId(), item.code().name(), item.field(), item.detail()))
                .toList());
        List<FieldChange> first = result.changes().stream().limit(DETAIL_CHANGE_LIMIT).toList();
        changes.saveAll(IntStream.range(0, first.size()).mapToObj(index -> toChange(runId, index, first.get(index))).toList());
    }

    private static IfcamSyncChange toChange(UUID runId, int index, FieldChange change) {
        return new IfcamSyncChange(runId, index, change.externalId(), change.action().name(), change.field(), change.before(),
                change.after(), change.cause());
    }

    private void logCompleted(IfcamSyncRun run, Instant started) {
        log.atInfo()
                .addKeyValue("operation", "ifcam.sync")
                .addKeyValue("outcome", "success")
                .addKeyValue("scenarioId", run.getScenarioId())
                .addKeyValue("runId", run.getId())
                .addKeyValue("kept", run.getKept())
                .addKeyValue("added", run.getAdded())
                .addKeyValue("removed", run.getRemoved())
                .addKeyValue("exceptions", run.getExceptions())
                .addKeyValue("fieldChanges", run.getFieldChanges())
                .addKeyValue("quarantined", run.getQuarantined())
                .addKeyValue("durationMs", Duration.between(started, clock.instant()).toMillis())
                .log("ifcam.sync.completed");
    }
}
