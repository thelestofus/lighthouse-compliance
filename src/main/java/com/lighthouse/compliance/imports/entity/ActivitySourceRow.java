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
@Table(name = "learning_activity_source_row")
public class ActivitySourceRow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "row_number")
    private int rowNumber;

    @Column(name = "activity_id")
    private UUID activityId;

    @Enumerated(EnumType.STRING)
    private SourceOutcome outcome;

    public ActivitySourceRow(UUID fileId, int rowNumber, UUID activityId, SourceOutcome outcome) {
        this.fileId = fileId;
        this.rowNumber = rowNumber;
        this.activityId = activityId;
        this.outcome = outcome;
    }
}
