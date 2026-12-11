package com.lighthouse.compliance.calculation.entity;

import com.lighthouse.compliance.calculation.domain.PersonState;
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
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "person_result")
public class PersonResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id")
    private UUID runId;

    @Column(name = "person_id")
    private UUID personId;

    private boolean active;

    private String category;

    @Column(name = "primary_bu")
    private String primaryBu;

    @Column(name = "bu_supported")
    private boolean buSupported;

    @Column(name = "pifor_group")
    private String piforGroup;

    @Column(name = "manager_person_id")
    private UUID managerPersonId;

    @Enumerated(EnumType.STRING)
    private PersonState state;

    private int obligations;

    @Column(name = "non_compliant")
    private int nonCompliant;

    @Column(name = "at_risk")
    private int atRisk;

    @Column(name = "compliant_count")
    private int compliantCount;

    @Builder
    private PersonResult(UUID runId, UUID personId, boolean active, String category, String primaryBu, boolean buSupported,
            String piforGroup, UUID managerPersonId, PersonState state, int obligations, int nonCompliant, int atRisk,
            int compliantCount) {
        this.runId = runId;
        this.personId = personId;
        this.active = active;
        this.category = category;
        this.primaryBu = primaryBu;
        this.buSupported = buSupported;
        this.piforGroup = piforGroup;
        this.managerPersonId = managerPersonId;
        this.state = state;
        this.obligations = obligations;
        this.nonCompliant = nonCompliant;
        this.atRisk = atRisk;
        this.compliantCount = compliantCount;
    }
}
