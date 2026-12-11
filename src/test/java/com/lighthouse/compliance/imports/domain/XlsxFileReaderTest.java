package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.support.RawXlsx.cell;
import static com.lighthouse.compliance.support.RawXlsx.dateNumberCell;
import static com.lighthouse.compliance.support.RawXlsx.inlineCell;
import static com.lighthouse.compliance.support.RawXlsx.numberCell;
import static com.lighthouse.compliance.support.RawXlsx.row;
import static com.lighthouse.compliance.support.RawXlsx.stringCell;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.lighthouse.compliance.support.RawXlsx;
import org.junit.jupiter.api.Test;

class XlsxFileReaderTest {

    private static final String HR_HEADER = row(1,
            stringCell("A1", "Email K Lx"), stringCell("B1", "Is Active"), stringCell("C1", "Employee Type"),
            stringCell("D1", "Start"), stringCell("E1", "Notes"), stringCell("F1", "Amount"),
            stringCell("G1", "Day"), stringCell("H1", "Inline"));

    @Test
    void readsEveryRawCellTypeIncludingIsoDates() {
        String data = HR_HEADER + row(2,
                stringCell("A2", "ana@example.invalid"), cell("B2", "b", "1"), stringCell("C2", "Staff"),
                cell("D2", "d", "2020-01-01T12:00:00.000Z"), cell("E2", "e", "#DIV/0!"), numberCell("F2", "7.0"),
                dateNumberCell("G2", "46023"), inlineCell("H2", "typed"));

        ParsedFile parsed = TabularFileReader.read(RawXlsx.workbook("Sheet1", data));

        assertThat(parsed.type()).isEqualTo(DatasetType.HR_EMPLOYEES);
        CsvRow first = parsed.rows().get(0);
        assertThat(first.rowNumber()).isEqualTo(2);
        assertThat(first.value("Email K Lx")).isEqualTo("ana@example.invalid");
        assertThat(first.value("Is Active")).isEqualTo("true");
        assertThat(first.value("Start")).isEqualTo("2020-01-01T12:00:00.000Z");
        assertThat(first.value("Notes")).isNull();
        assertThat(first.value("Amount")).isEqualTo("7");
        assertThat(first.value("Day")).isEqualTo("2026-01-01");
        assertThat(first.value("Inline")).isEqualTo("typed");
    }

    @Test
    void errorCellsBecomeWarningsOnTheRow() {
        String data = HR_HEADER + row(2, stringCell("A2", "ana@example.invalid"), cell("E2", "e", "#N/A"));

        ParsedFile parsed = TabularFileReader.read(RawXlsx.workbook("Sheet1", data));

        assertThat(parsed.diagnostics()).hasSize(1);
        RowDiagnostic diagnostic = parsed.diagnostics().get(0);
        assertThat(diagnostic.rowNumber()).isEqualTo(2);
        assertThat(diagnostic.severity()).isEqualTo(Severity.WARNING);
        assertThat(diagnostic.code()).isEqualTo("CELL_ERROR_VALUE");
        assertThat(diagnostic.column()).isEqualTo("Notes");
    }

    @Test
    void headerCellsAreNormalizedAndSheetNameMatchesWithSpaces() {
        String data = row(1,
                stringCell("A1", " KLx Int or Ext "), stringCell("B1", "Trainings groups  target"),
                stringCell("C1", "PIFOR training list to fullfil \"annuaire\""))
                + row(2, stringCell("A2", "INT"), stringCell("B2", "Group"), stringCell("C2", "G1|G2"));

        ParsedFile parsed = TabularFileReader.read(RawXlsx.workbook("IFCAM PIFOR List", data));

        assertThat(parsed.type()).isEqualTo(DatasetType.PIFOR_TARGET_GROUPS);
        assertThat(parsed.header()).containsExactly("KLx Int or Ext", "Trainings groups target",
                "PIFOR training list to fullfil \"annuaire\"");
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.rows().get(0).value("Trainings groups target")).isEqualTo("Group");
    }

    @Test
    void corruptWorkbookIsUnreadable() {
        byte[] corrupt = {'P', 'K', 3, 4, 1, 2, 3, 4, 5};

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(corrupt))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("UNREADABLE_XLSX"));
    }

    @Test
    void malformedSheetXmlIsUnreadable() {
        byte[] content = RawXlsx.workbook("Sheet1", "<row r=\"1\"><c r=\"A1\" t=\"str\"><v>unclosed");

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("UNREADABLE_XLSX"));
    }
}
