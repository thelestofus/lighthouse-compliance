package com.lighthouse.compliance.aiquality.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record AiQualityItemKey(@Column(name = "run_id") UUID runId, int position) implements Serializable {
}
