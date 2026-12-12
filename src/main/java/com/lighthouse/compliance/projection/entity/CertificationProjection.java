package com.lighthouse.compliance.projection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "certification_projection")
public class CertificationProjection {

    @Id
    @Column(name = "certification_id")
    private String certificationId;

    @Column(name = "person_id")
    private String personId;

    @Column(name = "email_key")
    private String emailKey;

    private String name;

    private String issuer;

    @Column(name = "obtained_date")
    private LocalDate obtainedDate;

    @Column(name = "expiration_date")
    private LocalDate expirationDate;

    @Column(name = "role_relevant")
    private boolean roleRelevant;

    @Column(name = "validation_state")
    private String validationState;

    @Column(name = "renews_certification_id")
    private String renewsCertificationId;

    @Column(name = "validated_on")
    private LocalDate validatedOn;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public CertificationProjection(String certificationId) {
        this.certificationId = certificationId;
    }

    public void apply(String personId, String emailKey, String name, String issuer, LocalDate obtainedDate,
            LocalDate expirationDate, boolean roleRelevant, String validationState, String renewsCertificationId,
            LocalDate validatedOn, UUID eventId, Instant updatedAt) {
        this.personId = personId;
        this.emailKey = emailKey;
        this.name = name;
        this.issuer = issuer;
        this.obtainedDate = obtainedDate;
        this.expirationDate = expirationDate;
        this.roleRelevant = roleRelevant;
        this.validationState = validationState;
        this.renewsCertificationId = renewsCertificationId;
        this.validatedOn = validatedOn;
        this.eventId = eventId;
        this.updatedAt = updatedAt;
    }
}
