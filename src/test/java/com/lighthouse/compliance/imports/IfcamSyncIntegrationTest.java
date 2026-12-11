package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.Xlsx;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.3S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class IfcamSyncIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SYNCS = "/api/compliance/ifcam/syncs";
    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    @BeforeEach
    void truncateSyncTables() {
        jdbc.execute("TRUNCATE compliance.ifcam_sync_change, compliance.ifcam_sync_exception, compliance.ifcam_sync_run, "
                + "compliance.stored_file");
    }

    private static List<Object> hrRow(String name, String email, String code, String active) {
        return DatasetHeaders.columns(DatasetHeaders.HR).stream().map(column -> (Object) switch ((String) column) {
            case "Full Name" -> name;
            case "Email K Lx" -> email;
            case "Is Active" -> active;
            case "Employee Type" -> "Internal";
            case "Internal KLx" -> code;
            case "Business Unit" -> "CACIB";
            case "Entry Date" -> "2026-01-05";
            case "Role" -> "Analyst";
            case "Job Title" -> "Analyst";
            default -> "";
        }).toList();
    }

    private void importSyntheticFiles() throws Exception {
        MockMultipartFile hr = csv("hr.xlsx", Xlsx.workbook("Sheet1", List.of(DatasetHeaders.columns(DatasetHeaders.HR),
                hrRow("Ana One", "ana@example.invalid", "K001", "true"), hrRow("Bob Two", "bob@example.invalid", "K002", "true"),
                hrRow("Cid Three", "cid@example.invalid", "K003", "false"))));
        MockMultipartFile structures = csv("structures.xlsx", Xlsx.workbook("Sheet1", List.of(
                DatasetHeaders.columns(DatasetHeaders.STRUCTURES), List.<Object>of("CACIB", "KLx_CACIB"))));
        MockMultipartFile groups = csv("groups.xlsx", Xlsx.workbook("IFCAM_PIFOR_List", List.of(
                DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS), List.<Object>of("KLx_Int", "Operational CACIB", "P1|P2"))));
        MockMultipartFile directory = csv("directory.csv", Csv.withBom(DatasetHeaders.PREVIOUS_DIRECTORY + "\r\n"
                + "I1;ana@example.invalid;One;Ana;ana@example.invalid;462;KLx_CACIB;Apprenant;2;Analyst;05/01/2026;KLx_Int;;K001;;2;"
                + "01/01/1990;;;;;;;;P2|P1;1;\r\n"
                + "I3;cid@example.invalid;Three;Cid;cid@example.invalid;462;KLx_CACIB;Apprenant;2;Analyst;05/01/2026;KLx_Int;;K003;;2;"
                + "01/01/1990;;;;2;;;;P1|P2;1;\r\n"));
        importAndWait(hr, structures, groups, directory);
    }

    private Json sync() throws Exception {
        return json(mockMvc.perform(post(SYNCS).with(training())).andExpect(status().isOk()));
    }

    private byte[] download(String path) throws Exception {
        return mockMvc.perform(get(path).with(training())).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    void runsTheSyncAndServesBothFilesWithStableBytes() throws Exception {
        importSyntheticFiles();
        Json first = sync();
        assertThat(first.integer("$.kept")).isEqualTo(1);
        assertThat(first.integer("$.added")).isEqualTo(1);
        assertThat(first.integer("$.removed")).isEqualTo(1);
        assertThat(first.integer("$.fieldChanges")).isZero();
        assertThat(first.integer("$.modifiedRecords")).isZero();
        assertThat(first.integer("$.exceptions")).isEqualTo(2);
        byte[] directory = download(first.text("$.downloads.directory"));
        byte[] report = download(first.text("$.downloads.changeReport"));
        assertThat(directory).startsWith(BOM);
        assertThat(new String(directory, StandardCharsets.UTF_8)).contains("\r\nNEW-K002;bob@example.invalid;Two;Bob;")
                .endsWith("\r\n").doesNotContain("I3;");
        assertThat(new String(report, StandardCharsets.UTF_8)).startsWith("﻿ExternalId,Action,Field,Before,After\r\n");
        Json second = sync();
        assertThat(download(second.text("$.downloads.directory"))).isEqualTo(directory);
        assertThat(download(second.text("$.downloads.changeReport"))).isEqualTo(report);
        assertThat(count("stored_file")).isEqualTo(2);
        assertThat(count("ifcam_sync_run")).isEqualTo(2);
    }

    @Test
    void detailListsTheFirstChangesAndAllExceptions() throws Exception {
        importSyntheticFiles();
        String id = sync().text("$.id");
        Json detail = getJson(SYNCS + "/" + id);
        assertThat(detail.text("$.summary.id")).isEqualTo(id);
        assertThat(detail.size("$.changes")).isEqualTo(2);
        assertThat(detail.size("$.exceptionList")).isEqualTo(2);
        assertThat(getJson(SYNCS).integer("$.totalItems")).isEqualTo(1);
    }

    @Test
    void employeesCannotRunOrDownload() throws Exception {
        mockMvc.perform(post(SYNCS).with(asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE"))).andExpect(status().isForbidden());
        mockMvc.perform(get(SYNCS).with(asUser("employee-1", "ana.employee", "ROLE_EMPLOYEE"))).andExpect(status().isForbidden());
        mockMvc.perform(post(SYNCS)).andExpect(status().isUnauthorized());
    }
}
