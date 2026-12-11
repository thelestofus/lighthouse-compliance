package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.lighthouse.compliance.support.Csv;
import com.lighthouse.compliance.support.CsvHeaders;
import com.lighthouse.compliance.support.Fixtures;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TabularFileReaderTest {

    @Test
    void ifcamFileLosesBomAndUsesSemicolon() {
        ParsedFile parsed = TabularFileReader.read(Fixtures.bytes(Fixtures.IFCAM_FILE));

        assertThat(parsed.type()).isEqualTo(DatasetType.IFCAM_ACTIVITY);
        assertThat(parsed.rows()).hasSize(6);
        assertThat(parsed.rows().get(0).value("ExternalId")).isEqualTo("EXT-001");
        assertThat(parsed.rows().get(0).value("Email address")).isEqualTo("ana.silva@example.invalid");
        assertThat(parsed.diagnostics()).isEmpty();
    }

    @Test
    void linkedInFileUsesComma() {
        ParsedFile parsed = TabularFileReader.read(Fixtures.bytes(Fixtures.LINKEDIN_FILE));

        assertThat(parsed.type()).isEqualTo(DatasetType.LINKEDIN_ACTIVITY);
        assertThat(parsed.rows()).hasSize(6);
        assertThat(parsed.rows().get(0).value("Unique User ID")).isEqualTo("U1");
        assertThat(parsed.rows().get(0).value("Last Viewed During Time Range (PST/PDT)")).isEqualTo("10/23/26, 8:18 AM");
    }

    @Test
    void providerComesFromTheHeader() {
        ParsedFile parsed = TabularFileReader.read(Fixtures.bytes(Fixtures.PLURALSIGHT_FILE));

        assertThat(parsed.type()).isEqualTo(DatasetType.PLURALSIGHT_ACTIVITY);
        assertThat(parsed.rows()).hasSize(6);
    }

    @Test
    void firstDataRowIsRowTwo() {
        ParsedFile parsed = TabularFileReader.read(Fixtures.bytes(Fixtures.LINKEDIN_FILE));

        assertThat(parsed.rows()).extracting(CsvRow::rowNumber).containsExactly(2, 3, 4, 5, 6, 7);
    }

    @Test
    void fileWithoutBomIsAccepted() {
        byte[] content = Csv.plain(CsvHeaders.PLURALSIGHT + "\r\n"
                + "Account,Team,Ana,Example,ana@example.invalid,,2026-10-01,Course,P1,Path,2,2026-10-10,2026,10,1.5,1,,,\r\n");

        ParsedFile parsed = TabularFileReader.read(content);

        assertThat(parsed.type()).isEqualTo(DatasetType.PLURALSIGHT_ACTIVITY);
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.rows().get(0).value("ContentId")).isEqualTo("P1");
    }

    @Test
    void unknownHeaderIsRejected() {
        byte[] content = Csv.withBom("Alpha,Beta\r\n1,2\r\n");

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("UNKNOWN_FORMAT"));
    }

    @Test
    void missingRequiredColumnIsRejected() {
        byte[] content = Csv.withBom(CsvHeaders.IFCAM.replace(";Dernier accès", "") + "\r\n");

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content))
                .satisfies(exception -> {
                    assertThat(exception.code()).isEqualTo("MISSING_COLUMNS");
                    assertThat(exception.getMessage()).contains("Dernier accès");
                });
    }

    @Test
    void invalidUtf8IsRejected() {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        content.writeBytes((CsvHeaders.PLURALSIGHT + "\r\n").getBytes(StandardCharsets.UTF_8));
        content.write(0xC3);
        content.write(0x28);

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content.toByteArray()))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("INVALID_ENCODING"));
    }

    @Test
    void duplicatedHeaderNameIsRejectedAsUnreadable() {
        byte[] content = Csv.withBom("RequestID,RequestID,Justification\r\nR1,R1,x\r\n");

        assertThatExceptionOfType(FileRejectedException.class)
                .isThrownBy(() -> TabularFileReader.read(content))
                .satisfies(exception -> assertThat(exception.code()).isEqualTo("UNREADABLE_CSV"));
    }
}
