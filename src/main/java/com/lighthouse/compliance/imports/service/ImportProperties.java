package com.lighthouse.compliance.imports.service;

import com.lighthouse.compliance.imports.domain.IfcamMinutesComma;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("lighthouse.imports")
public record ImportProperties(
        @Min(1) int maxFilesPerBatch,
        @NotNull DataSize maxFileSize,
        @Min(1) int maxBatchesPerUser,
        @NotNull Duration userWindow,
        @Min(1) int maxPendingBatches,
        @NotNull Duration staleAfter,
        @NotNull IfcamMinutesComma ifcamMinutesComma) {
}
