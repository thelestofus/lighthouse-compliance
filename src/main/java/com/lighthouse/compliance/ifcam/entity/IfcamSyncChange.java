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
@Table(name = "ifcam_sync_change")
public class IfcamSyncChange {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "sync_run_id")
    private UUID syncRunId;

    @Column(name = "change_order")
    private int changeOrder;

    @Column(name = "external_id")
    private String externalId;

    private String action;
    private String field;

    @Column(name = "before_value")
    private String beforeValue;

    @Column(name = "after_value")
    private String afterValue;

    private String cause;

    public IfcamSyncChange(UUID syncRunId, int changeOrder, String externalId, String action, String field, String beforeValue,
            String afterValue, String cause) {
        this.syncRunId = syncRunId;
        this.changeOrder = changeOrder;
        this.externalId = externalId;
        this.action = action;
        this.field = field;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
        this.cause = cause;
    }
}
