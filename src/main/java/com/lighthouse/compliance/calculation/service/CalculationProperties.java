package com.lighthouse.compliance.calculation.service;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("lighthouse.calculation")
public record CalculationProperties(
        @Min(1) int maxRunningRecalculations,
        @Min(1) int recalculationRetryAfterSeconds,
        @Min(1) int maxSimulations) {
}
