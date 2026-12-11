package com.lighthouse.compliance.imports.entity;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.domain.SourceRecordData;
import com.lighthouse.compliance.platform.persistence.JsonMapConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "source_record")
public class SourceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dataset_type")
    @Enumerated(EnumType.STRING)
    private DatasetType datasetType;

    @Column(name = "natural_key")
    private String naturalKey;

    @Column(name = "record_values")
    @Convert(converter = JsonMapConverter.class)
    private Map<String, String> values;

    @Column(name = "content_hash")
    private String contentHash;

    @Column(name = "source_order")
    private int sourceOrder;

    @Column(name = "present_in_latest")
    private boolean presentInLatest;

    @Column(name = "first_file_id")
    private UUID firstFileId;

    @Column(name = "first_row_number")
    private int firstRowNumber;

    @Column(name = "last_file_id")
    private UUID lastFileId;

    @Column(name = "last_row_number")
    private int lastRowNumber;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    private long version;

    private SourceRecord(DatasetType datasetType, SourceRecordData data, UUID fileId, int rowNumber, Instant now) {
        this.datasetType = datasetType;
        this.naturalKey = data.naturalKey();
        this.firstFileId = fileId;
        this.firstRowNumber = rowNumber;
        this.createdAt = now;
        apply(data, fileId, rowNumber, now);
    }

    public static SourceRecord create(DatasetType datasetType, SourceRecordData data, UUID fileId, int rowNumber, Instant now) {
        return new SourceRecord(datasetType, data, fileId, rowNumber, now);
    }

    public void apply(SourceRecordData data, UUID fileId, int rowNumber, Instant now) {
        this.values = data.values();
        this.contentHash = data.contentHash();
        this.sourceOrder = rowNumber;
        this.presentInLatest = true;
        this.lastFileId = fileId;
        this.lastRowNumber = rowNumber;
        this.updatedAt = now;
    }

    public void confirmPresent(int rowNumber) {
        this.sourceOrder = rowNumber;
        this.presentInLatest = true;
    }

    public void markAbsent() {
        this.presentInLatest = false;
    }
}
