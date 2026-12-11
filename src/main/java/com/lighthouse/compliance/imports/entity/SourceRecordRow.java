package com.lighthouse.compliance.imports.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "source_record_row")
public class SourceRecordRow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "row_number")
    private int rowNumber;

    @Column(name = "record_id")
    private UUID recordId;

    @Enumerated(EnumType.STRING)
    private SourceOutcome outcome;

    public SourceRecordRow(UUID fileId, int rowNumber, UUID recordId, SourceOutcome outcome) {
        this.fileId = fileId;
        this.rowNumber = rowNumber;
        this.recordId = recordId;
        this.outcome = outcome;
    }
}
