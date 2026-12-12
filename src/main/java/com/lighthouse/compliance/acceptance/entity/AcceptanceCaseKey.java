package com.lighthouse.compliance.acceptance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record AcceptanceCaseKey(@Column(name = "run_id") UUID runId, @Column(name = "case_id") String caseId)
        implements Serializable {
}
