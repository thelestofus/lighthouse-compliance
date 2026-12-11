package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Csv;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceRecordMapperTest {

    @Test
    void hrKeyIsTrimmedAndLowercase() {
        MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.HR_EMPLOYEES,
                Csv.row(2, "Email K Lx", "  Ana.Silva@Example.invalid ", "Is Active", "true", "Team", ""));

        SourceRecordData record = mapped.record().orElseThrow();
        assertThat(record.naturalKey()).isEqualTo("ana.silva@example.invalid");
        assertThat(record.values()).containsOnlyKeys("Email K Lx", "Is Active");
    }

    @Test
    void compositeKeyJoinsTheColumns() {
        MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.LEARNING_PATHS,
                Csv.row(2, "PathID", "P1", "ModuleID", "M2"));

        assertThat(mapped.record().orElseThrow().naturalKey()).isEqualTo("P1|M2");
    }

    @Test
    void blankKeyIsRejectedAsMissingValue() {
        MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.TRAINING_REQUESTS,
                Csv.row(4, "RequestID", " ", "Justification", "x"));

        assertThat(mapped.record()).isEmpty();
        assertThat(mapped.diagnostics()).singleElement().satisfies(diagnostic -> {
            assertThat(diagnostic.code()).isEqualTo("MISSING_VALUE");
            assertThat(diagnostic.severity()).isEqualTo(Severity.ERROR);
            assertThat(diagnostic.rowNumber()).isEqualTo(4);
        });
    }

    @Test
    void movementWithAJsonObjectIsAccepted() {
        MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.HR_MOVEMENTS,
                Csv.row(2, "MovementID", "M1", "AfterJSON", "{\"Team\":\"A\"}", "BeforeJSON", "not checked"));

        assertThat(mapped.record()).isPresent();
        assertThat(mapped.record().orElseThrow().values()).containsEntry("AfterJSON", "{\"Team\":\"A\"}");
    }

    @Test
    void movementWithoutAJsonObjectIsRejected() {
        for (String after : List.of("{broken", "[1,2]", "plain text", " ")) {
            MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.HR_MOVEMENTS,
                    Csv.row(2, "MovementID", "M1", "AfterJSON", after));

            assertThat(mapped.record()).isEmpty();
            assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("INVALID_JSON");
        }
    }

    @Test
    void nulCharacterRejectsTheRow() {
        MappedSourceRow mapped = SourceRecordMapper.map(DatasetType.TRAINING_REQUESTS,
                Csv.row(2, "RequestID", "R1", "Justification", "bad\u0000value"));

        assertThat(mapped.record()).isEmpty();
        assertThat(mapped.diagnostics()).extracting(RowDiagnostic::code).containsExactly("INVALID_CHARACTER");
    }

    @Test
    void duplicatedKeysKeepTheFirstRowAndRejectTheOthers() {
        List<MappedSourceRow> mapped = List.of(
                SourceRecordMapper.map(DatasetType.TRAINING_APPROVALS, Csv.row(2, "ApprovalID", "A1", "Decision", "yes")),
                SourceRecordMapper.map(DatasetType.TRAINING_APPROVALS, Csv.row(3, "ApprovalID", "A1", "Decision", "no")));

        AcceptedSourceRows accepted = AcceptedSourceRows.rejectingRepeatedKeys(mapped);

        assertThat(accepted.rows()).extracting(AcceptedSourceRow::rowNumber).containsExactly(2);
        assertThat(accepted.diagnostics()).singleElement().satisfies(diagnostic -> {
            assertThat(diagnostic.code()).isEqualTo("DUPLICATE_KEY");
            assertThat(diagnostic.rowNumber()).isEqualTo(3);
            assertThat(diagnostic.outcome()).isEqualTo(DiagnosticOutcomes.ROW_REJECTED);
        });
    }
}
