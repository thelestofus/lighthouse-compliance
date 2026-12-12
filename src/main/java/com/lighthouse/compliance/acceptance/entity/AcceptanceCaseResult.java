package com.lighthouse.compliance.acceptance.entity;

import com.lighthouse.compliance.acceptance.domain.AcceptanceResult;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "acceptance_case_result")
public class AcceptanceCaseResult {

    @EmbeddedId
    private AcceptanceCaseKey id;

    private String role;

    @Enumerated(EnumType.STRING)
    private AcceptanceResult result;

    private String observed;
    private String evidence;

    public AcceptanceCaseResult(AcceptanceCaseKey id, String role, AcceptanceResult result, String observed, String evidence) {
        this.id = id;
        this.role = role;
        this.result = result;
        this.observed = observed;
        this.evidence = evidence;
    }
}
