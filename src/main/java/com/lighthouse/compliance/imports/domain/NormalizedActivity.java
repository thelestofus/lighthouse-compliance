package com.lighthouse.compliance.imports.domain;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public record NormalizedActivity(
        ActivityProvider provider,
        String naturalKey,
        String sourcePersonRef,
        String sourceEmail,
        String contentId,
        String contentName,
        String contentType,
        String groupingCode,
        String sessionLabel,
        ActivityDates dates,
        boolean completed,
        BigDecimal progressPercent,
        BigDecimal observedHours,
        BigDecimal estimatedHours,
        FilePeriod sourcePeriod,
        Map<String, String> sourceValues,
        String requestId) {

    public NormalizedActivity withNaturalKey(String key) {
        return new NormalizedActivity(provider, key, sourcePersonRef, sourceEmail, contentId, contentName, contentType,
                groupingCode, sessionLabel, dates, completed, progressPercent, observedHours, estimatedHours,
                sourcePeriod, sourceValues, requestId);
    }

    public String contentHash() {
        String canonical = String.join("\u001f",
                Objects.toString(sourcePersonRef), Objects.toString(sourceEmail), contentId,
                Objects.toString(contentName), Objects.toString(contentType), Objects.toString(groupingCode),
                Objects.toString(sessionLabel), dates.canonical(), Boolean.toString(completed), plain(progressPercent),
                plain(observedHours), plain(estimatedHours), sourcePeriod.label(), new TreeMap<>(sourceValues).toString());
        return Sha256.hex(canonical.getBytes(StandardCharsets.UTF_8));
    }

    private static String plain(BigDecimal value) {
        return value == null ? "null" : value.stripTrailingZeros().toPlainString();
    }

    public record ActivityDates(
            LocalDate registrationStart,
            LocalDate registrationEnd,
            LocalDate startedOn,
            LocalDate lastActivityOn,
            LocalDate completedOn,
            LocalDate activityDate) {

        String canonical() {
            return registrationStart + "|" + registrationEnd + "|" + startedOn + "|" + lastActivityOn + "|"
                    + completedOn + "|" + activityDate;
        }
    }
}
