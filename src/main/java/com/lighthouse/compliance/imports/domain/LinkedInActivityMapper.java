package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.COMPLETED_AT;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.CONTENT_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.CONTENT_NAME;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.CONTENT_TYPE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.EMAIL;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.HOURS_VIEWED;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.LAST_VIEWED;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.PERCENT_COMPLETED;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.STARTED;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.LinkedInColumns.USER_ID;

import com.lighthouse.compliance.imports.domain.NormalizedActivity.ActivityDates;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class LinkedInActivityMapper implements ActivityRowMapper {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("M/d/yy, h:mm a", Locale.US);
    private static final Pattern DURATION = Pattern.compile("(\\d+):([0-5]\\d):([0-5]\\d)");
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);
    private static final BigDecimal SECONDS_PER_MINUTE = BigDecimal.valueOf(60);
    private static final BigDecimal FULL_PROGRESS = BigDecimal.valueOf(100);
    private static final int HOURS_SCALE = 6;

    @Override
    public ActivityProvider provider() {
        return ActivityProvider.LINKEDIN_LEARNING;
    }

    @Override
    public MappedRow map(CsvRow row, FileContext context) {
        RowReader reader = new RowReader(row);
        String userId = reader.required(USER_ID);
        String email = reader.email(EMAIL);
        String contentId = reader.required(CONTENT_ID);
        BigDecimal progress = percent(reader);
        BigDecimal hours = reader.withinHoursColumn(HOURS_VIEWED, hoursViewed(reader));
        LocalDate started = reader.dateOfDateTime(STARTED, DATE_TIME);
        LocalDate lastViewed = reader.dateOfDateTime(LAST_VIEWED, DATE_TIME);
        LocalDate completedAt = reader.dateOfDateTime(COMPLETED_AT, DATE_TIME);
        String contentName = reader.text(CONTENT_NAME);
        String contentType = reader.text(CONTENT_TYPE);
        if (reader.rejected()) {
            return reader.reject();
        }
        boolean completed = completedAt != null || (progress != null && progress.compareTo(FULL_PROGRESS) == 0);
        if (completedAt != null && started != null && completedAt.isBefore(started)) {
            reader.warning("COMPLETED_BEFORE_STARTED", COMPLETED_AT, "The completion date is earlier than the start date.");
        }
        LocalDate activityDate = Stream.of(lastViewed, completedAt, started).filter(Objects::nonNull).findFirst().orElse(null);
        if (activityDate == null) {
            reader.warning("NO_ACTIVITY_DATE", null, "The row has no date and stays out of interval totals.",
                    DiagnosticOutcomes.EXCLUDED_FROM_INTERVAL_TOTALS);
        }
        if (hours == null) {
            reader.info("OBSERVED_HOURS_MISSING", HOURS_VIEWED, "Observed hours are missing, not zero.",
                    DiagnosticOutcomes.KEPT_AS_MISSING);
        }
        String period = context.period().known() ? context.period().label() : "unknown";
        String key = String.join("|", "linkedin", userId, contentId, period);
        return reader.accept(new NormalizedActivity(
                ActivityProvider.LINKEDIN_LEARNING, key, userId, email, contentId, contentName, contentType, null, null,
                new ActivityDates(null, null, started, lastViewed, completedAt, activityDate),
                completed, progress, hours, null, context.period(), reader.sourceValues(), null));
    }

    private static BigDecimal percent(RowReader reader) {
        String raw = reader.text(PERCENT_COMPLETED);
        if (raw == null) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(raw.replace("%", "").strip());
            if (value.signum() < 0 || value.compareTo(FULL_PROGRESS) > 0) {
                reader.error("PROGRESS_OUT_OF_RANGE", PERCENT_COMPLETED, "Progress must be between 0% and 100%.");
                return null;
            }
            return value;
        } catch (NumberFormatException exception) {
            reader.error("INVALID_NUMBER", PERCENT_COMPLETED, "The value '" + raw + "' is not a percentage.");
            return null;
        }
    }

    private static BigDecimal hoursViewed(RowReader reader) {
        String raw = reader.text(HOURS_VIEWED);
        if (raw == null) {
            return null;
        }
        Matcher matcher = DURATION.matcher(raw);
        if (matcher.matches()) {
            BigDecimal seconds = new BigDecimal(matcher.group(1)).multiply(SECONDS_PER_HOUR)
                    .add(new BigDecimal(matcher.group(2)).multiply(SECONDS_PER_MINUTE))
                    .add(new BigDecimal(matcher.group(3)));
            return seconds.divide(SECONDS_PER_HOUR, HOURS_SCALE, RoundingMode.HALF_UP);
        }
        try {
            BigDecimal value = new BigDecimal(raw);
            if (value.signum() >= 0) {
                return value;
            }
        } catch (NumberFormatException exception) {
            reader.ignored("INVALID_HOURS", HOURS_VIEWED, "The value '" + raw + "' is not a duration; hours stay missing.", raw);
            return null;
        }
        reader.ignored("INVALID_HOURS", HOURS_VIEWED, "Negative hours are ignored; hours stay missing.", raw);
        return null;
    }
}
