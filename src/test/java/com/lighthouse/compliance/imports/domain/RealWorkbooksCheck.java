package com.lighthouse.compliance.imports.domain;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("real-data")
class RealWorkbooksCheck {

    private static final Path DIRECTORY = Path.of(System.getProperty("real.data.dir"));
    private static final List<String> FILES = List.of(
            "KLx360_Employee_ 18 Nov 2026 15_15.xlsx",
            "IFCAM_PIFOR_Training_List_2026.xlsx",
            "Referencial_IFCAM_Structure_2026.xlsx",
            "DetailsColonnes_FichierFluxAnnuaireIFCAM.xlsx");

    @Test
    void readsTheRealWorkbooks() throws IOException {
        for (String file : FILES) {
            describe(file);
        }
    }

    private static void describe(String file) throws IOException {
        try {
            ParsedFile parsed = TabularFileReader.read(Files.readAllBytes(DIRECTORY.resolve(file)));
            System.out.println(file + " | " + parsed.type() + " | rows=" + parsed.rows().size()
                    + " | warnings=" + parsed.diagnostics().size() + " | header=" + parsed.header());
        } catch (FileRejectedException exception) {
            System.out.println(file + " | REJECTED " + exception.code());
        }
    }
}
