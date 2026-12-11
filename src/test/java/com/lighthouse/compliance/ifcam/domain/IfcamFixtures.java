package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.ScenarioParameters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class IfcamFixtures {

    static final IfcamRules RULES = new IfcamRules("IPRM", "NEW-", "462", "Apprenant", "2", "Job Title",
            EmptyManagerPolicy.KEEP_PREVIOUS);
    static final ScenarioParameters PARAMETERS = ScenarioParameters.defaults();

    private IfcamFixtures() {
    }

    static Map<String, String> map(String... columnsAndValues) {
        Map<String, String> row = new LinkedHashMap<>();
        for (int index = 0; index < columnsAndValues.length; index += 2) {
            row.put(columnsAndValues[index], columnsAndValues[index + 1]);
        }
        return row;
    }

    static Map<String, String> map(Map<String, String> base, String... columnsAndValues) {
        Map<String, String> row = new LinkedHashMap<>(base);
        row.putAll(map(columnsAndValues));
        return row;
    }

    static Map<String, String> previous(String id, String email, String name, String code, String category, String structure,
            String title, String started, String manager, String pifor) {
        String[] names = name.split(" ", 2);
        return map("ExternalID", id, "Login", email, "LastName", names[1], "FirstName", names[0], "Email", email,
                "Import_DomainExternalId", "462", "Structures.Structure.ExternalId", structure, "Import_CodeProfils", "Apprenant",
                "Prefix", "2", "PositionTitle", title, "JobStartedOn", started, "Category", category, "ManagerExternalId", manager,
                "Code", code, "Gender", "2", "BornOn", "01/01/1990", "Language!", "2", "OptionalField4#", pifor,
                "OptionalEnumField42", "1");
    }

    static Map<String, String> hr(String name, String email, String type, String code, String businessUnit, String role,
            String title, String entry, String managerEmail) {
        boolean internal = "Internal".equals(type);
        return map("Full Name", name, "Employee Type", type, "Internal KLx", internal ? code : "", "External KLx",
                internal ? "" : code, "Business Unit", businessUnit, "Email K Lx", email, "Entry Date", entry, "Role", role,
                "Job Title", title, "Manager Email", managerEmail, "Date Of Birth", "1990-01-01T12:00:00.000Z", "Gender", "Female",
                "Is Active", "true");
    }

    static Map<String, String> inactive(Map<String, String> hr) {
        Map<String, String> copy = new LinkedHashMap<>(hr);
        copy.put("Is Active", "false");
        copy.put("Leave Date", "2026-12-02");
        return copy;
    }

    static List<Map<String, String>> structures() {
        return List.of(map("BU KLx 360", "CACIB", "Structure Name", "KLx_CACIB"),
                map("BU KLx 360", "AZQORE", "Structure Name", "KLx_AZQORE"));
    }

    static List<Map<String, String>> piforGroups() {
        return List.of(
                map("Trainings groups target", "Operational CACIB", "PIFOR1", "GRB|GRC"),
                map("Trainings groups target", "Operational (w/o CACIB)", "PIFOR1", "GRA|GRB|GRC"),
                map("Trainings groups target", "PRM CACIB", "PIFOR1", "GRB|GRC|GRD"),
                map("Trainings groups target", "KLx-ext CACIB", "PIFOR1", "GRC"));
    }
}
