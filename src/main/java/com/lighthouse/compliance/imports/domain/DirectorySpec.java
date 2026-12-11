package com.lighthouse.compliance.imports.domain;

import java.util.ArrayList;
import java.util.List;

public final class DirectorySpec {

    private static final List<String> EXPECTED_HEADER = List.of(
            "ExternalId", "Login", "LastName", "FirstName", "Mail", "Import_DomainExternalId",
            "Structures.Structure.ExternalId", "Import_CodeProfils", "Prefix", "PositionTitle", "JobStartedOn#", "Category",
            "ManagerExternalId#", "Code", "PasswordClear!", "Gender", "BornOn", "DomainStartedOn#", "StartedOn#",
            "FinishedOn#", "Language!", "OptionalField1", "OptionalField2", "OptionalField3", "OptionalField4#",
            "OptionalEnumField4#", "OptionalField5", "ImportName");

    private DirectorySpec() {
    }

    public static RowDiagnostic verify(List<String> header) {
        List<String> differences = differences(header);
        if (differences.isEmpty()) {
            return RowDiagnostic.fileLevel(Severity.INFO, "DIRECTORY_SPEC_VERIFIED", null,
                    "The directory output headers match the expected " + EXPECTED_HEADER.size() + " columns in order.");
        }
        return RowDiagnostic.fileLevel(Severity.ERROR, "DIRECTORY_SPEC_MISMATCH", null, String.join("; ", differences));
    }

    private static List<String> differences(List<String> header) {
        List<String> differences = new ArrayList<>();
        List<String> missing = EXPECTED_HEADER.stream().filter(column -> !header.contains(column)).toList();
        List<String> unexpected = header.stream().filter(column -> !EXPECTED_HEADER.contains(column)).toList();
        if (!missing.isEmpty()) {
            differences.add("Missing columns: " + String.join(", ", missing));
        }
        if (!unexpected.isEmpty()) {
            differences.add("Unexpected columns: " + String.join(", ", unexpected));
        }
        if (missing.isEmpty() && unexpected.isEmpty() && !header.equals(EXPECTED_HEADER)) {
            differences.add("The columns are not in the expected order.");
        }
        return differences;
    }
}
