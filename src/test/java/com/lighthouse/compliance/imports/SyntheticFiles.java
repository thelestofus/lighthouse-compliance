package com.lighthouse.compliance.imports;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Xlsx;
import java.util.List;
import org.springframework.mock.web.MockMultipartFile;

final class SyntheticFiles {

    private SyntheticFiles() {
    }

    static List<Object> hrRow(String email, String active) {
        return DatasetHeaders.columns(DatasetHeaders.HR).stream().map(column -> (Object) switch ((String) column) {
            case "Email K Lx" -> email;
            case "Is Active" -> active;
            case "Employee Type" -> "Internal";
            case "Business Unit" -> "CACIB";
            case "Entry Date" -> "2026-01-05";
            case "Role" -> "Analyst";
            default -> "";
        }).toList();
    }

    static MockMultipartFile hr() {
        return AbstractImportIntegrationTest.csv("hr.xlsx", Xlsx.workbook("Sheet1", List.of(
                DatasetHeaders.columns(DatasetHeaders.HR), hrRow("ana@example.invalid", "true"), hrRow("bob@example.invalid", "false"))));
    }

    static MockMultipartFile structures() {
        return AbstractImportIntegrationTest.csv("structures.xlsx", Xlsx.workbook("Sheet1", List.of(
                DatasetHeaders.columns(DatasetHeaders.STRUCTURES), List.<Object>of("CACIB", "Structure"))));
    }

    static MockMultipartFile groups() {
        return AbstractImportIntegrationTest.csv("groups.xlsx", Xlsx.workbook("IFCAM_PIFOR_List", List.of(
                DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS), List.<Object>of("KLx_Int", "Operational CACIB", "P1"))));
    }

    static MockMultipartFile mapping() {
        return AbstractImportIntegrationTest.csv("mapping.csv", Csv.withBom(DatasetHeaders.PIFOR_MAPPING + "\r\nP1,C1,PC1,30,\r\n"));
    }

    static MockMultipartFile catalogue() {
        return AbstractImportIntegrationTest.csv("catalogue.csv", Csv.withBom(DatasetHeaders.CATALOGUE + "\r\nC1,P,PC1,Title,Cat,2,10,true,,\r\n"));
    }

    static MockMultipartFile supplementary() {
        return AbstractImportIntegrationTest.csv("supplementary.csv", Csv.withBom(DatasetHeaders.SUPPLEMENTARY + "\r\n"
                + "A1,ana@example.invalid,P,PC1,C1,100,2026-01-20,2026-01-18,2.5,,\r\n"
                + "A2,ghost@example.invalid,P,PC1,C1,100,2026-01-20,2026-01-18,2.5,,\r\n"));
    }

    static MockMultipartFile assignments() {
        return AbstractImportIntegrationTest.csv("assignments.csv", Csv.withBom(DatasetHeaders.ASSIGNMENTS
                + "\r\nAS1,ana@example.invalid,C1,Mandatory,2026-01-10,2026-03-10,\r\n"));
    }

    static MockMultipartFile platformAccess() {
        return AbstractImportIntegrationTest.csv("access.csv", Csv.withBom(DatasetHeaders.PLATFORM_ACCESS
                + "\r\nAC1,ana@example.invalid,Pluralsight,Active,2027-01-01,\r\n"));
    }
}
