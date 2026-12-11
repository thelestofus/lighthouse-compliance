package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.Xlsx;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.2S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class SourceRecordImportIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SOURCE_RECORDS = "/api/compliance/source-records";

    private static MockMultipartFile requests(String name, String... rows) {
        return csv(name, Csv.withBom(DatasetHeaders.REQUESTS + "\r\n" + String.join("\r\n", rows) + "\r\n"));
    }

    private static MockMultipartFile catalogue(String name, String... rows) {
        return csv(name, Csv.withBom(DatasetHeaders.CATALOGUE + "\r\n" + String.join("\r\n", rows) + "\r\n"));
    }

    private static String catalogueRow(String course) {
        return course + ",P,PC-" + course + ",Title " + course + ",Cat,2,10,true,,";
    }

    private static String requestRow(String id) {
        return id + ",ana@example.invalid,C1,2026-10-01,10,EUR,OPEN,Because,";
    }

    private String presentFlag(String type, String key) {
        return jdbc.queryForObject("SELECT present_in_latest::text FROM compliance.source_record "
                + "WHERE dataset_type = ? AND natural_key = ?", String.class, type, key);
    }

    @Test
    void snapshotDatasetMarksRecordsMissingFromTheLatestFileAsAbsent() throws Exception {
        importAndWait(catalogue("first.csv", catalogueRow("C1"), catalogueRow("C2")));
        String second = importAndWait(catalogue("second.csv", catalogueRow("C1")));

        Json batch = getJson(IMPORTS + "/" + second);

        assertThat(batch.text("$.files[0].datasetType")).isEqualTo("TRAINING_CATALOGUE");
        assertThat(batch.text("$.files[0].datasetKind")).isEqualTo("COMPLEMENTARY");
        assertThat(batch.integer("$.files[0].counts.skipped")).isEqualTo(1);
        assertThat(presentFlag("TRAINING_CATALOGUE", "C1")).isEqualTo("true");
        assertThat(presentFlag("TRAINING_CATALOGUE", "C2")).isEqualTo("false");
    }

    @Test
    void appendDatasetNeverClearsThePresenceFlag() throws Exception {
        importAndWait(requests("first.csv", requestRow("R1"), requestRow("R2")));
        String second = importAndWait(requests("second.csv", requestRow("R3")));

        Json batch = getJson(IMPORTS + "/" + second);

        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(1);
        assertThat(presentFlag("TRAINING_REQUESTS", "R1")).isEqualTo("true");
        assertThat(presentFlag("TRAINING_REQUESTS", "R2")).isEqualTo("true");
        assertThat(presentFlag("TRAINING_REQUESTS", "R3")).isEqualTo("true");
        assertThat(count("source_record")).isEqualTo(3);
    }

    @Test
    void duplicateKeyInOneFileKeepsTheFirstRowAndRejectsTheOthers() throws Exception {
        String batchId = importAndWait(requests("dup.csv", requestRow("R1"), requestRow("R1"), requestRow("R2")));

        Json batch = getJson(IMPORTS + "/" + batchId);
        String fileId = batch.text("$.files[0].id");
        Json diagnostics = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + fileId + "&code=DUPLICATE_KEY");

        assertThat(batch.integer("$.files[0].counts.rowsRead")).isEqualTo(3);
        assertThat(batch.integer("$.files[0].counts.rejected")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(2);
        assertThat(diagnostics.integer("$.totalItems")).isEqualTo(1);
        assertThat(diagnostics.integer("$.items[0].rowNumber")).isEqualTo(3);
        assertThat(diagnostics.text("$.items[0].outcome")).isEqualTo("ROW_REJECTED");
        assertThat(diagnostics.text("$.items[0].severity")).isEqualTo("ERROR");
    }

    @Test
    void reimportingTheSameFileSkipsEveryRow() throws Exception {
        importAndWait(requests("same.csv", requestRow("R1"), requestRow("R2")));
        String second = importAndWait(requests("same.csv", requestRow("R1"), requestRow("R2")));

        Json batch = getJson(IMPORTS + "/" + second);

        assertThat(batch.integer("$.files[0].counts.skipped")).isEqualTo(2);
        assertThat(batch.integer("$.files[0].counts.added")).isZero();
        assertThat(batch.integer("$.files[0].counts.updated")).isZero();
        assertThat(count("source_record_row")).isEqualTo(4);
    }

    @Test
    void changedRowIsUpdated() throws Exception {
        importAndWait(requests("a.csv", requestRow("R1")));
        String second = importAndWait(requests("b.csv", requestRow("R1").replace("Because", "Other reason")));

        assertThat(getJson(IMPORTS + "/" + second).integer("$.files[0].counts.updated")).isEqualTo(1);
    }

    @Test
    void supplementaryActivityGoesToLearningActivities() throws Exception {
        String row = "A1,ana@example.invalid,P,PC1,C1,100,2026-10-05,2026-10-03,2.5,,R1";
        byte[] content = Csv.withBom(DatasetHeaders.SUPPLEMENTARY + "\r\n" + row + "\r\n");

        String batchId = importAndWait(csv("supplementary.csv", content));

        Json batch = getJson(IMPORTS + "/" + batchId);
        Json activities = getJson("/api/compliance/activities?provider=SUPPLEMENTARY");
        assertThat(batch.text("$.files[0].datasetType")).isEqualTo("SUPPLEMENTARY_ACTIVITY");
        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(1);
        assertThat(activities.integer("$.totalItems")).isEqualTo(1);
        assertThat(activities.bool("$.items[0].completed")).isTrue();
        assertThat(jdbc.queryForObject("SELECT request_id FROM compliance.learning_activity", String.class)).isEqualTo("R1");
    }

    @Test
    void directorySpecIsVerifiedWithoutStoringRows() throws Exception {
        List<Object> header = new ArrayList<>();
        header.add(null);
        header.addAll(DatasetHeaders.columns(DatasetHeaders.DIRECTORY_SPEC));
        MockMultipartFile spec = csv("spec.xlsx", Xlsx.workbook("Utilisateurs", List.of(header)));

        String batchId = importAndWait(spec);

        Json batch = getJson(IMPORTS + "/" + batchId);
        String fileId = batch.text("$.files[0].id");
        Json diagnostics = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + fileId);
        assertThat(batch.text("$.files[0].status")).isEqualTo("PROCESSED");
        assertThat(batch.text("$.files[0].datasetType")).isEqualTo("IFCAM_DIRECTORY_SPEC");
        assertThat(batch.integer("$.files[0].counts.rowsRead")).isZero();
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("DIRECTORY_SPEC_VERIFIED");
        assertThat(diagnostics.text("$.items[0].severity")).isEqualTo("INFO");
        assertThat(count("source_record")).isZero();
    }

    @Test
    void directorySpecMismatchIsAnError() throws Exception {
        List<Object> header = new ArrayList<>();
        header.add(null);
        header.addAll(DatasetHeaders.columns(DatasetHeaders.DIRECTORY_SPEC.replace("Login,", "")));
        MockMultipartFile spec = csv("spec.xlsx", Xlsx.workbook("Utilisateurs", List.of(header)));

        String batchId = importAndWait(spec);

        String fileId = getJson(IMPORTS + "/" + batchId).text("$.files[0].id");
        Json diagnostics = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + fileId);
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("DIRECTORY_SPEC_MISMATCH");
        assertThat(diagnostics.text("$.items[0].detail")).isEqualTo("Missing columns: Login");
    }

    @Test
    void hrWorkbookIsStoredAsASnapshot() throws Exception {
        List<Object> header = DatasetHeaders.columns(DatasetHeaders.HR);
        List<Object> row = new ArrayList<>(java.util.Collections.nCopies(header.size(), null));
        row.set(header.indexOf("Email K Lx"), "Ana@Example.invalid");
        row.set(header.indexOf("Is Active"), true);
        MockMultipartFile hr = csv("hr.xlsx", Xlsx.workbookWithBlankRow("Sheet1", header, row));

        String batchId = importAndWait(hr);

        Json batch = getJson(IMPORTS + "/" + batchId);
        assertThat(batch.text("$.files[0].datasetType")).isEqualTo("HR_EMPLOYEES");
        assertThat(batch.text("$.files[0].datasetKind")).isEqualTo("REFERENCE");
        assertThat(batch.integer("$.files[0].counts.rowsRead")).isEqualTo(2);
        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].counts.rejected")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].diagnostics.warning")).isZero();
        assertThat(presentFlag("HR_EMPLOYEES", "ana@example.invalid")).isEqualTo("true");
    }

    @Test
    void corruptWorkbookIsRejectedWithoutFailingTheBatch() throws Exception {
        List<Object> header = DatasetHeaders.columns(DatasetHeaders.HR);
        List<Object> row = new ArrayList<>(java.util.Collections.nCopies(header.size(), null));
        row.set(header.indexOf("Email K Lx"), "Ana@Example.invalid");
        MockMultipartFile first = csv("first.xlsx", Xlsx.workbook("Sheet1", List.of(header, row)));
        MockMultipartFile corrupt = csv("corrupt.xlsx", new byte[] {'P', 'K', 3, 4, 9, 9, 9});
        MockMultipartFile last = csv("last.xlsx", Xlsx.workbook("Sheet1", List.of(header, row)));

        String batchId = importAndWait(first, corrupt, last);

        Json batch = getJson(IMPORTS + "/" + batchId);
        String corruptId = batch.text("$.files[1].id");
        Json diagnostics = getJson(IMPORTS + "/" + batchId + "/diagnostics?fileId=" + corruptId);
        assertThat(batch.text("$.status")).isEqualTo("COMPLETED");
        assertThat(batch.text("$.files[0].status")).isEqualTo("PROCESSED");
        assertThat(batch.text("$.files[1].status")).isEqualTo("REJECTED");
        assertThat(batch.text("$.files[2].status")).isEqualTo("PROCESSED");
        assertThat(diagnostics.text("$.items[0].code")).isEqualTo("UNREADABLE_XLSX");
    }

    @Test
    void sourceRecordsEndpointListsRecordsWithProvenance() throws Exception {
        String batchId = importAndWait(requests("first.csv", requestRow("R2"), requestRow("R1")));
        importAndWait(requests("second.csv", requestRow("R2")));

        Json page = getJson(SOURCE_RECORDS + "?datasetType=TRAINING_REQUESTS&size=10");

        assertThat(page.integer("$.totalItems")).isEqualTo(2);
        assertThat(page.text("$.items[0].naturalKey")).isEqualTo("R2");
        assertThat(page.text("$.items[0].datasetType")).isEqualTo("TRAINING_REQUESTS");
        assertThat(page.bool("$.items[0].presentInLatest")).isTrue();
        assertThat(page.text("$.items[0].values.Justification")).isEqualTo("Because");
        assertThat(page.size("$.items[0].sources")).isEqualTo(2);
        assertThat(page.text("$.items[0].sources[0].batchId")).isEqualTo(batchId);
        assertThat(page.text("$.items[0].sources[0].fileName")).isEqualTo("first.csv");
        assertThat(page.text("$.items[0].sources[0].rowNumber")).isEqualTo("2");
        assertThat(page.text("$.items[0].sources[0].outcome")).isEqualTo("CREATED");
        assertThat(page.text("$.items[0].sources[1].outcome")).isEqualTo("UNCHANGED");
        assertThat(page.text("$.items[1].naturalKey")).isEqualTo("R1");
    }

    @Test
    void sourceRecordsEndpointIsForTrainingOnlyAndValidatesTheSize() throws Exception {
        fetch(SOURCE_RECORDS, asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE")).andExpect(status().isForbidden());
        fetch(SOURCE_RECORDS + "?size=101").andExpect(status().isBadRequest());
        fetch(SOURCE_RECORDS + "?datasetType=NOPE").andExpect(status().isBadRequest());
        fetch(SOURCE_RECORDS).andExpect(status().isOk());
    }

    @Test
    void fileWithADuplicatedHeaderIsRejectedAndTheBatchStillCompletes() throws Exception {
        MockMultipartFile duplicated = csv("duplicated.csv",
                Csv.withBom("RequestID,RequestID,Justification\r\nR1,R1,x\r\n"));

        String batchId = importAndWait(requests("before.csv", requestRow("R1")), duplicated,
                requests("after.csv", requestRow("R2")));

        Json batch = getJson(IMPORTS + "/" + batchId);
        assertThat(batch.text("$.status")).isEqualTo("COMPLETED");
        assertThat(batch.text("$.files[0].status")).isEqualTo("PROCESSED");
        assertThat(batch.text("$.files[1].status")).isEqualTo("REJECTED");
        assertThat(batch.text("$.files[2].status")).isEqualTo("PROCESSED");
        assertThat(batch.integer("$.files[2].counts.added")).isEqualTo(1);
    }

    @Test
    void cellWithANulCharacterRejectsOnlyThatRow() throws Exception {
        String batchId = importAndWait(requests("nul.csv", requestRow("R1").replace("Because", "bad\u0000text"),
                requestRow("R2")));

        Json batch = getJson(IMPORTS + "/" + batchId);
        assertThat(batch.text("$.status")).isEqualTo("COMPLETED");
        assertThat(batch.integer("$.files[0].counts.rejected")).isEqualTo(1);
        assertThat(batch.integer("$.files[0].counts.added")).isEqualTo(1);
    }
}
