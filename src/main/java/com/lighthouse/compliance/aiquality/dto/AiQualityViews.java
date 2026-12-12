package com.lighthouse.compliance.aiquality.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AiQualityViews {

    public static final int MAX_ITEMS = 500;

    private AiQualityViews() {
    }

    public record ItemRequest(@Size(max = 100) String role, @Size(max = 50) String language,
            @NotBlank @Size(max = 4000) String question, @Size(max = 200) String metric, @Size(max = 200) String scope,
            @Size(max = 4000) String expected, @Size(max = 4000) String actual, Boolean matched,
            @Size(max = 4000) String evidence) {
    }

    public record RunRequest(@NotNull Instant executedAt, @NotBlank @Size(max = 100) String mode,
            @NotBlank @Size(max = 200) String environment,
            @NotEmpty @Size(max = MAX_ITEMS) List<@NotNull @Valid ItemRequest> items) {
    }

    public record ItemView(int position, String role, String language, String question, String metric, String scope,
            String expected, String actual, Boolean matched, String evidence) {
    }

    public record Counts(int total, int matched, int mismatched, int notExecuted) {
    }

    public record RunView(UUID runId, Instant executedAt, String mode, String environment, String recordedBy, Counts counts,
            List<ItemView> items) {
    }
}
