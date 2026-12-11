package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.DatasetHeaders;
import com.lighthouse.compliance.support.Xlsx;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DatasetDetectionTest {

    static Stream<Arguments> csvDatasets() {
        return Stream.of(
                Arguments.of(DatasetHeaders.PREVIOUS_DIRECTORY, DatasetType.IFCAM_PREVIOUS_DIRECTORY),
                Arguments.of(DatasetHeaders.CONTRACT_HISTORY, DatasetType.HR_CONTRACT_HISTORY),
                Arguments.of(DatasetHeaders.MOVEMENTS, DatasetType.HR_MOVEMENTS),
                Arguments.of(DatasetHeaders.PIFOR_MAPPING, DatasetType.PIFOR_COURSE_MAPPING),
                Arguments.of(DatasetHeaders.CATALOGUE, DatasetType.TRAINING_CATALOGUE),
                Arguments.of(DatasetHeaders.SUPPLEMENTARY, DatasetType.SUPPLEMENTARY_ACTIVITY),
                Arguments.of(DatasetHeaders.REQUESTS, DatasetType.TRAINING_REQUESTS),
                Arguments.of(DatasetHeaders.APPROVALS, DatasetType.TRAINING_APPROVALS),
                Arguments.of(DatasetHeaders.ASSIGNMENTS, DatasetType.TRAINING_ASSIGNMENTS),
                Arguments.of(DatasetHeaders.CERTIFICATIONS, DatasetType.CERTIFICATIONS),
                Arguments.of(DatasetHeaders.LEARNING_PATHS, DatasetType.LEARNING_PATHS),
                Arguments.of(DatasetHeaders.PATH_ASSIGNMENTS, DatasetType.LEARNING_PATH_ASSIGNMENTS),
                Arguments.of(DatasetHeaders.PLATFORM_ACCESS, DatasetType.PLATFORM_ACCESS));
    }

    @ParameterizedTest
    @MethodSource("csvDatasets")
    void csvDatasetIsDetectedByHeader(String header, DatasetType expected) {
        ParsedFile parsed = TabularFileReader.read(Csv.withBom(header + "\r\n"));

        assertThat(parsed.type()).isEqualTo(expected);
        assertThat(parsed.type().kind()).isEqualTo(expected == DatasetType.IFCAM_PREVIOUS_DIRECTORY
                ? DatasetKind.REFERENCE : DatasetKind.COMPLEMENTARY);
    }

    @Test
    void previousDirectoryIgnoresTheTrailingDelimiterColumn() {
        byte[] content = Csv.withBom(DatasetHeaders.PREVIOUS_DIRECTORY + "\r\n"
                + "E1;l1;Last;First;a@example.invalid;D;S;P;;;;;;;;;;;;;;;;;;;\r\n");

        ParsedFile parsed = TabularFileReader.read(content);

        assertThat(parsed.header()).hasSize(26);
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.diagnostics()).isEmpty();
    }

    @Test
    void hrWorkbookIsDetectedOnSheetOne() {
        byte[] content = Xlsx.workbook("Sheet1", List.of(DatasetHeaders.columns(DatasetHeaders.HR)));

        assertThat(TabularFileReader.read(content).type()).isEqualTo(DatasetType.HR_EMPLOYEES);
    }

    @Test
    void structureWorkbookIsDetectedOnSheetOne() {
        byte[] content = Xlsx.workbook("Sheet1", List.of(DatasetHeaders.columns(DatasetHeaders.STRUCTURES)));

        ParsedFile parsed = TabularFileReader.read(content);

        assertThat(parsed.type()).isEqualTo(DatasetType.STRUCTURE_REFERENCE);
        assertThat(parsed.type().kind()).isEqualTo(DatasetKind.REFERENCE);
    }

    @Test
    void pioforGroupsWorkbookIsDetectedOnItsSheet() {
        byte[] content = Xlsx.workbook("IFCAM_PIFOR_List", List.of(DatasetHeaders.columns(DatasetHeaders.PIFOR_GROUPS)));

        assertThat(TabularFileReader.read(content).type()).isEqualTo(DatasetType.PIFOR_TARGET_GROUPS);
    }

    @Test
    void directorySpecWorkbookHasNoRowsAndSkipsTheEmptyFirstCell() {
        List<Object> header = new ArrayList<>();
        header.add(null);
        header.addAll(DatasetHeaders.columns(DatasetHeaders.DIRECTORY_SPEC));
        byte[] content = Xlsx.workbook("Utilisateurs", List.of(header, List.of("ignored")));

        ParsedFile parsed = TabularFileReader.read(content);

        assertThat(parsed.type()).isEqualTo(DatasetType.IFCAM_DIRECTORY_SPEC);
        assertThat(parsed.header()).hasSize(28);
        assertThat(parsed.rows()).isEmpty();
    }

    @Test
    void workbookWithoutAMatchingSheetIsUnknownFormat() {
        byte[] content = Xlsx.workbook("Other", List.of(DatasetHeaders.columns(DatasetHeaders.STRUCTURES)));

        org.assertj.core.api.Assertions.assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("UNKNOWN_FORMAT"));
    }

    @Test
    void workbookBooleansAreTextAndBlankRowsAreSkippedKeepingSheetRowNumbers() {
        List<Object> header = DatasetHeaders.columns(DatasetHeaders.HR);
        List<Object> row = new ArrayList<>(java.util.Collections.nCopies(header.size(), null));
        row.set(header.indexOf("Email K Lx"), "Ana@Example.invalid");
        row.set(header.indexOf("Is Active"), true);
        row.set(header.indexOf("Is Invited"), false);
        row.set(header.indexOf("Internal KLx"), 7);
        byte[] content = Xlsx.workbookWithBlankRow("Sheet1", header, row);

        ParsedFile parsed = TabularFileReader.read(content);

        assertThat(parsed.rows()).extracting(CsvRow::rowNumber).containsExactly(2, 5);
        assertThat(parsed.rows().get(0).value("Is Active")).isEqualTo("true");
        assertThat(parsed.rows().get(0).value("Is Invited")).isEqualTo("false");
        assertThat(parsed.rows().get(0).value("Internal KLx")).isEqualTo("7");
        assertThat(parsed.diagnostics()).isEmpty();
    }
}
