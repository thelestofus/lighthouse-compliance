package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.Xlsx;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.32S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class IfcamChangeTraceIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SYNCS = "/api/compliance/ifcam/syncs";
    private static final String MOVEMENT = "M-1";

    @BeforeEach
    void truncateSyncTables() {
        jdbc.execute("TRUNCATE compliance.ifcam_sync_change, compliance.ifcam_sync_exception, compliance.ifcam_sync_run, "
                + "compliance.stored_file");
    }

    private static List<Object> hrRow(String name, String email, String code) {
        return DatasetHeaders.columns(DatasetHeaders.HR).stream().map(column -> (Object) switch ((String) column) {
            case "Full Name" -> name;
            case "Email K Lx" -> email;
            case "Is Active" -> "true";
            case "Employee Type" -> "Internal";
            case "Internal KLx" -> code;
            case "Business Unit" -> "CACIB";
            case "Entry Date" -> "2026-01-05";
            case "Role" -> "Analyst";
            case "Job Title" -> "Analyst";
            default -> "";
        }).toList();
    }

    private static String directoryLine(String id, String email, String code) {
        return id + ";" + email + ";Last;First;" + email + ";462;KLx_CACIB;Apprenant;2;Clerk;05/01/2026;KLx_Int;;" + code
                + ";;2;01/01/1990;;;;;;;;P1|P2;1;\r\n";
    }

    private static MockMultipartFile hr(List<List<Object>> people) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(DatasetHeaders.columns(DatasetHeaders.HR));
        rows.addAll(people);
        return csv("hr.xlsx", Xlsx.workbook("Sheet1", rows));
    }

    private static MockMultipartFile structures() {
        return csv("structures.xlsx", Xlsx.workbook("Sheet1", List.of(
                DatasetHeaders.columns(DatasetHeaders.STRUCTURES), List.<Object>of("CACIB", "KLx_CACIB"))));
    }

    private static MockMultipartFile groups() {
        return csv("groups.xlsx", Xlsx.workbook("IFCAM_PIFOR_List", List.of(
                DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS), List.<Object>of("KLx_Int", "Operational CACIB", "P1|P2"))));
    }

    private static MockMultipartFile directory(String... lines) {
        return csv("directory.csv", Csv.withBom(DatasetHeaders.PREVIOUS_DIRECTORY + "\r\n" + String.join("", lines)));
    }

    private static MockMultipartFile movements() {
        return csv("movements.csv", Csv.withBom(DatasetHeaders.MOVEMENTS + "\r\n"
                + MOVEMENT + ",S,2026-01-05,bob@example.invalid,,{},\"{\"\"Job Title\"\":\"\"Analyst\"\"}\",test\r\n"));
    }

    private void importSmallDataset() throws Exception {
        importAndWait(hr(List.of(hrRow("Ana One", "ana@example.invalid", "K001"), hrRow("Bob Two", "bob@example.invalid", "K002"))),
                structures(), groups(), movements(),
                directory(directoryLine("I1", "ana@example.invalid", "K001"), directoryLine("I2", "bob@example.invalid", "K002")));
    }

    private Json sync() throws Exception {
        return json(mockMvc.perform(post(SYNCS).with(training())).andExpect(status().isOk()));
    }

    private Json changes(String syncId, String query) throws Exception {
        return getJson(SYNCS + "/" + syncId + "/changes" + query);
    }

    private byte[] download(String path) throws Exception {
        return mockMvc.perform(get(path).with(training())).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    void aMovementChangeAndAnHrOnlyChangeCarryTheirOwnLineage() throws Exception {
        importSmallDataset();
        String syncId = sync().text("$.id");

        Json movement = changes(syncId, "?externalId=I2&field=PositionTitle");
        assertThat(movement.integer("$.totalItems")).isEqualTo(1);
        assertThat(movement.text("$.items[0].action")).isEqualTo("Modified");
        assertThat(movement.text("$.items[0].before")).isEqualTo("Clerk");
        assertThat(movement.text("$.items[0].after")).isEqualTo("Analyst");
        assertThat(movement.text("$.items[0].cause")).isEqualTo(MOVEMENT);
        assertThat(movement.text("$.items[0].movementId")).isEqualTo(MOVEMENT);
        assertThat(movement.text("$.items[0].sourceFile")).isEqualTo("movements.csv");
        assertThat(movement.integer("$.items[0].sourceRow")).isEqualTo(2);

        Json hrOnly = changes(syncId, "?externalId=I1&field=PositionTitle");
        assertThat(hrOnly.integer("$.totalItems")).isEqualTo(1);
        assertThat(hrOnly.text("$.items[0].cause")).isEqualTo("HR_REFRESH");
        assertThat(hrOnly.isNull("$.items[0].movementId")).isTrue();
        assertThat(hrOnly.text("$.items[0].sourceFile")).isEqualTo("hr.xlsx");
        assertThat(hrOnly.integer("$.items[0].sourceRow")).isEqualTo(2);
    }

    @Test
    void filtersAndPaginationNarrowTheChanges() throws Exception {
        importSmallDataset();
        String syncId = sync().text("$.id");

        Json all = changes(syncId, "");
        Json byPerson = changes(syncId, "?externalId=I1");
        Json byField = changes(syncId, "?field=PositionTitle");
        Json paged = changes(syncId, "?size=1&page=1");
        assertThat(byField.integer("$.totalItems")).isEqualTo(2);
        assertThat(byPerson.texts("$.items[*].externalId")).containsOnly("I1");
        assertThat(byPerson.integer("$.totalItems")).isLessThan(all.integer("$.totalItems"));
        assertThat(paged.size("$.items")).isEqualTo(1);
        assertThat(paged.integer("$.page")).isEqualTo(1);
        assertThat(paged.integer("$.totalPages")).isEqualTo(all.integer("$.totalItems"));
        assertThat(paged.integer("$.items[0].changeOrder")).isEqualTo(1);
        assertThat(changes(syncId, "?externalId=nobody").integer("$.totalItems")).isZero();
    }

    @Test
    void everyChangeIsStoredBeyondTheDetailPreview() throws Exception {
        List<List<Object>> people = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < 210; index++) {
            people.add(hrRow("Person " + index, "p" + index + "@example.invalid", "K" + index));
            lines.add(directoryLine("I" + index, "p" + index + "@example.invalid", "K" + index));
        }
        importAndWait(hr(people), structures(), groups(), directory(lines.toArray(String[]::new)));
        Json run = sync();
        String syncId = run.text("$.id");

        int stored = count("ifcam_sync_change");
        assertThat(stored).isGreaterThan(200).isEqualTo(run.integer("$.fieldChanges"));
        assertThat(changes(syncId, "").integer("$.totalItems")).isEqualTo(stored);
        assertThat(changes(syncId, "?size=200&page=" + stored / 200).size("$.items")).isEqualTo(stored % 200);
        assertThat(getJson(SYNCS + "/" + syncId).size("$.changes")).isEqualTo(200);
        mockMvc.perform(get(SYNCS + "/" + syncId + "/changes?size=201").with(training())).andExpect(status().isBadRequest());
    }

    @Test
    void changesOfAnUnknownSyncAreNotFound() throws Exception {
        mockMvc.perform(get(SYNCS + "/" + UUID.randomUUID() + "/changes").with(training())).andExpect(status().isNotFound());
    }

    @Test
    void changesAndExportsAreTrainingOnly() throws Exception {
        importSmallDataset();
        String syncId = sync().text("$.id");
        List<RequestPostProcessor> blocked = List.of(
                asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE"),
                asUser("manager-1", "mia.manager", "ROLE_MANAGER"),
                asUser("finance-1", "fiona.finance", "ROLE_FINANCE"));
        for (String path : List.of("/changes", "/directory.csv", "/change-report.csv")) {
            mockMvc.perform(get(SYNCS + "/" + syncId + path)).andExpect(status().isUnauthorized());
            for (RequestPostProcessor user : blocked) {
                mockMvc.perform(get(SYNCS + "/" + syncId + path).with(user)).andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void exportsAndChangesExposeOnlyTheRequestedSync() throws Exception {
        importSmallDataset();
        Json first = sync();
        String firstId = first.text("$.id");
        byte[] firstDirectory = download(first.text("$.downloads.directory"));
        byte[] firstReport = download(first.text("$.downloads.changeReport"));
        int firstTotal = changes(firstId, "").integer("$.totalItems");

        importAndWait(hr(List.of(hrRow("Ana One", "ana@example.invalid", "K001"), hrRow("Bob Two", "bob@example.invalid", "K002"),
                hrRow("Cy Three", "cy@example.invalid", "K003"))));
        Json second = sync();
        byte[] secondDirectory = download(second.text("$.downloads.directory"));
        byte[] secondReport = download(second.text("$.downloads.changeReport"));

        assertThat(secondDirectory).isNotEqualTo(firstDirectory);
        assertThat(secondReport).isNotEqualTo(firstReport);
        assertThat(download(first.text("$.downloads.directory"))).isEqualTo(firstDirectory);
        assertThat(download(first.text("$.downloads.changeReport"))).isEqualTo(firstReport);
        assertThat(changes(firstId, "").integer("$.totalItems")).isEqualTo(firstTotal);
        assertThat(changes(second.text("$.id"), "").integer("$.totalItems")).isGreaterThan(firstTotal);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compliance.ifcam_sync_change WHERE sync_run_id = ?::uuid", Integer.class,
                firstId)).isEqualTo(firstTotal);
    }
}
