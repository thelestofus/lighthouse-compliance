package com.lighthouse.compliance.imports;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Json;
import com.lighthouse.compliance.support.Xlsx;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;

abstract class AbstractViewsIntegrationTest extends AbstractImportIntegrationTest {

    static final String ME = "/api/compliance/me";
    static final String TEAM = "/api/compliance/team";
    static final String DASHBOARD = "/api/compliance/dashboard";
    static final String PEOPLE = "/api/compliance/people";
    static final String KPIS = "/api/compliance/kpis";
    static final String AUDIT = "/api/compliance/audit";
    static final String CACHE_PREFIX = "lighthouse:compliance:v1:";
    static final String BASELINE_RECALCULATE = "/api/compliance/scenarios/00000000-0000-0000-0000-000000000001/recalculate";

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:8").withExposedPorts(6379);

    @Autowired
    StringRedisTemplate redis;

    @BeforeEach
    void clearCache() {
        Set<String> keys = redis.keys(CACHE_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
    }

    static RequestPostProcessor employee(String name) {
        return asUser("sub-" + name, name, "ROLE_EMPLOYEE");
    }

    static RequestPostProcessor manager(String name) {
        return asUser("sub-" + name, name, "ROLE_MANAGER");
    }

    static RequestPostProcessor finance() {
        return asUser("sub-finance", "fiona.finance", "ROLE_FINANCE");
    }

    private static List<Object> hrRow(String name, String managerName) {
        return DatasetHeaders.columns(DatasetHeaders.HR).stream().map(column -> (Object) switch ((String) column) {
            case "Email K Lx" -> name + "@example.invalid";
            case "Full Name" -> name.toUpperCase() + " Example";
            case "Job Title" -> "Engineer";
            case "Team" -> "Core";
            case "Manager Email" -> managerName.isEmpty() ? "" : managerName + "@example.invalid";
            case "Is Active" -> "true";
            case "Employee Type" -> "Internal";
            case "Business Unit" -> "CACIB";
            case "Entry Date" -> "2026-01-05";
            case "Role" -> "Analyst";
            default -> "";
        }).toList();
    }

    static MockMultipartFile hr() {
        return csv("hr.xlsx", Xlsx.workbook("Sheet1", List.of(DatasetHeaders.columns(DatasetHeaders.HR),
                hrRow("mgra", ""), hrRow("mgrb", ""), hrRow("tina", ""),
                hrRow("ana", "mgra"), hrRow("bob", "mgra"), hrRow("cid", "mgrb"))));
    }

    static MockMultipartFile structures() {
        return csv("structures.xlsx", Xlsx.workbook("Sheet1", List.of(
                DatasetHeaders.columns(DatasetHeaders.STRUCTURES), List.<Object>of("CACIB", "Structure"))));
    }

    static MockMultipartFile groups() {
        return csv("groups.xlsx", Xlsx.workbook("IFCAM_PIFOR_List", List.of(
                DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS), List.<Object>of("KLx_Int", "Operational CACIB", "P1"))));
    }

    static MockMultipartFile mapping() {
        return csv("mapping.csv", Csv.withBom(DatasetHeaders.PIFOR_MAPPING + "\r\nP1,C1,PC1,30,\r\n"));
    }

    static MockMultipartFile catalogue() {
        return csv("catalogue.csv", Csv.withBom(DatasetHeaders.CATALOGUE + "\r\nC1,P,PC1,Ethics basics,Cat,2,10,true,,\r\n"));
    }

    static MockMultipartFile supplementary(String fileName, String... rows) {
        return csv(fileName, Csv.withBom(DatasetHeaders.SUPPLEMENTARY + "\r\n" + String.join("\r\n", rows) + "\r\n"));
    }

    static String completion(String activityId, String email) {
        return activityId + "," + email + "@example.invalid,P,PC1,C1,100,2026-01-20,2026-01-18,2.5,,";
    }

    void importDirectory() throws Exception {
        importAndWait(hr(), structures(), groups(), mapping(), catalogue(),
                supplementary("supplementary.csv", completion("A1", "ana"), completion("A2", "ghost")));
    }

    void completeBobAndRecalculate() throws Exception {
        importAndWait(supplementary("supplementary-bob.csv", completion("A3", "bob")));
    }

    String personId(String name) {
        return jdbc.queryForObject("SELECT id FROM compliance.person WHERE email_key = ?", String.class, name + "@example.invalid");
    }

    String baselineRunId() {
        return jdbc.queryForObject("SELECT current_run_id FROM compliance.scenario WHERE kind = 'BASELINE'", String.class);
    }

    Json recalculate() throws Exception {
        return json(mockMvc.perform(post(BASELINE_RECALCULATE).with(training())).andExpect(status().isOk()));
    }

    static UUID unknownId() {
        return UUID.fromString("00000000-0000-0000-0000-0000000000ff");
    }
}
