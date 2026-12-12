package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.25S",
        "lighthouse.imports.max-batches-per-user=1000",
        "lighthouse.calculation.debounce=PT2H"
})
class DatasetEventOrderingIntegrationTest extends AbstractImportIntegrationTest {

    private static final String BASELINE_RECALCULATE = "/api/compliance/scenarios/00000000-0000-0000-0000-000000000001/recalculate";

    private void importHrAndCatalogue() throws Exception {
        importAndWait(SyntheticFiles.hr(), SyntheticFiles.structures(), SyntheticFiles.groups(), SyntheticFiles.mapping(),
                SyntheticFiles.catalogue());
    }

    private List<String> outboxEventTypes() {
        return jdbc.queryForList("SELECT event_type FROM compliance.outbox_event "
                + "WHERE event_type IN ('compliance.people.updated', 'compliance.dataset.imported') ORDER BY created_at, id", String.class);
    }

    private int pendingFiles() {
        return jdbc.queryForObject("SELECT count(*) FROM compliance.import_file WHERE learning_publish_pending", Integer.class);
    }

    @Test
    void peopleDirectoryEventPrecedesTheDatasetEventsOfTheSameBatch() throws Exception {
        importHrAndCatalogue();

        assertThat(outboxEventTypes()).containsExactly("compliance.people.updated", "compliance.dataset.imported");
        assertThat(pendingFiles()).isZero();
    }

    @Test
    void filesLeftPendingByACrashArePublishedByTheNextBaselineRun() throws Exception {
        importHrAndCatalogue();
        jdbc.update("DELETE FROM compliance.outbox_event WHERE event_type = 'compliance.dataset.imported'");
        jdbc.update("UPDATE compliance.import_file SET learning_publish_pending = true WHERE dataset_type = 'TRAINING_CATALOGUE'");

        mockMvc.perform(post(BASELINE_RECALCULATE).with(training())).andExpect(status().isOk());

        assertThat(outboxEventTypes()).containsExactly("compliance.people.updated", "compliance.people.updated",
                "compliance.dataset.imported");
        assertThat(pendingFiles()).isZero();
    }

    @Test
    void pendingFilesAreSentInDependencyOrderWhateverTheProcessingOrder() throws Exception {
        importAndWait(SyntheticFiles.hr(), SyntheticFiles.structures(), SyntheticFiles.groups(), SyntheticFiles.mapping(),
                SyntheticFiles.assignments(), SyntheticFiles.platformAccess(), SyntheticFiles.catalogue());
        jdbc.update("DELETE FROM compliance.outbox_event WHERE event_type = 'compliance.dataset.imported'");
        jdbc.update("UPDATE compliance.import_file SET learning_publish_pending = true, processed_at = now() "
                + "WHERE dataset_type = 'TRAINING_CATALOGUE'");
        jdbc.update("UPDATE compliance.import_file SET learning_publish_pending = true, processed_at = now() - interval '2 minutes' "
                + "WHERE dataset_type = 'PLATFORM_ACCESS'");
        jdbc.update("UPDATE compliance.import_file SET learning_publish_pending = true, processed_at = now() - interval '1 minute' "
                + "WHERE dataset_type = 'TRAINING_ASSIGNMENTS'");

        mockMvc.perform(post(BASELINE_RECALCULATE).with(training())).andExpect(status().isOk());

        assertThat(jdbc.queryForList("SELECT payload::jsonb ->> 'datasetType' FROM compliance.outbox_event "
                + "WHERE event_type = 'compliance.dataset.imported' ORDER BY created_at, id", String.class))
                .containsExactly("TRAINING_CATALOGUE", "TRAINING_ASSIGNMENTS", "PLATFORM_ACCESS");
    }
}
