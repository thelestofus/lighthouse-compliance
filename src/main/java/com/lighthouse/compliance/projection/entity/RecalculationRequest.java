package com.lighthouse.compliance.projection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "recalculation_request")
public class RecalculationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String reason;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "requested_at")
    private Instant requestedAt;

    public RecalculationRequest(String reason, UUID eventId, String correlationId, Instant requestedAt) {
        this.reason = reason;
        this.eventId = eventId;
        this.correlationId = correlationId;
        this.requestedAt = requestedAt;
    }
}
