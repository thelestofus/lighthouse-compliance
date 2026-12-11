package com.lighthouse.compliance.ifcam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "ifcam_sync_exception")
public class IfcamSyncException {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "sync_run_id")
    private UUID syncRunId;

    @Column(name = "external_id")
    private String externalId;

    private String code;
    private String field;
    private String detail;

    public IfcamSyncException(UUID syncRunId, String externalId, String code, String field, String detail) {
        this.syncRunId = syncRunId;
        this.externalId = externalId;
        this.code = code;
        this.field = field;
        this.detail = detail;
    }
}
