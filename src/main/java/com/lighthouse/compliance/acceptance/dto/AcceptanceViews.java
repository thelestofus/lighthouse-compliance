package com.lighthouse.compliance.acceptance.dto;

import com.lighthouse.compliance.acceptance.domain.AcceptanceCases;
import com.lighthouse.compliance.acceptance.domain.AcceptanceResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AcceptanceViews {

    private AcceptanceViews() {
    }

    public record CaseRequest(@NotNull @Pattern(regexp = AcceptanceCases.ID_PATTERN) String caseId, @Size(max = 100) String role,
            @NotNull @Pattern(regexp = AcceptanceCases.RESULT_PATTERN) String result, @Size(max = 4000) String observed,
            @Size(max = 4000) String evidence) {
    }

    public record RunRequest(@NotNull Instant executedAt, @NotBlank @Size(max = 200) String environment,
            @NotNull @Size(max = AcceptanceCases.TOTAL) List<@NotNull @Valid CaseRequest> cases) {
    }

    public record CaseView(String caseId, String role, AcceptanceResult result, String observed, String evidence) {
    }

    public record RunView(UUID runId, Instant executedAt, String environment, String recordedBy, List<CaseView> cases) {
    }

    public record Report(String filename, byte[] content) {
    }
}
