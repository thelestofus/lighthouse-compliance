package com.lighthouse.compliance.projection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "request_projection")
public class RequestProjection {

    @Id
    @Column(name = "request_id")
    private String requestId;

    @Column(name = "person_id")
    private String personId;

    @Column(name = "course_id")
    private String courseId;

    @Column(name = "certification_id")
    private String certificationId;

    @Column(name = "request_date")
    private LocalDate requestDate;

    @Column(name = "cost_eur", precision = 14, scale = 2)
    private BigDecimal costEur;

    private boolean paid;

    private String state;

    private String stage;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public RequestProjection(String requestId) {
        this.requestId = requestId;
    }

    public void apply(String personId, String courseId, String certificationId, LocalDate requestDate, BigDecimal costEur, boolean paid, String state,
            String stage, UUID eventId, Instant updatedAt) {
        this.personId = personId;
        this.courseId = courseId;
        this.certificationId = certificationId;
        this.requestDate = requestDate;
        this.costEur = costEur;
        this.paid = paid;
        this.state = state;
        this.stage = stage;
        this.eventId = eventId;
        this.updatedAt = updatedAt;
    }
}
