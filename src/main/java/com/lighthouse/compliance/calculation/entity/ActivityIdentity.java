package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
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
@Table(name = "activity_identity")
public class ActivityIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(name = "person_id")
    private UUID personId;

    @Enumerated(EnumType.STRING)
    private ResolutionStatus status;

    public ActivityIdentity(UUID runId, UUID activityId, UUID personId, ResolutionStatus status) {
        this.runId = runId;
        this.activityId = activityId;
        this.personId = personId;
        this.status = status;
    }
}
