package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.COMPLETION;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.CONTENT_DURATION;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.CONTENT_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.CONTENT_NAME;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.CONTENT_TYPE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.EMAIL;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.LAST_VIEW_DATE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.MONTH;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.START_DATE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.TOTAL_HOURS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.PluralsightColumns.YEAR;

import com.lighthouse.compliance.imports.domain.NormalizedActivity.ActivityDates;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public final class PluralsightActivityMapper implements ActivityRowMapper {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public ActivityProvider provider() {
        return ActivityProvider.PLURALSIGHT;
    }

    @Override
    public MappedRow map(CsvRow row, FileContext context) {
        RowReader reader = new RowReader(row);
        String email = reader.email(EMAIL);
        String contentId = reader.required(CONTENT_ID);
        BigDecimal rawCompletion = completion(reader);
        BigDecimal observedHours = reader.withinHoursColumn(TOTAL_HOURS, totalHours(reader));
        BigDecimal estimatedHours = reader.withinHoursColumn(CONTENT_DURATION, reader.decimal(CONTENT_DURATION).orElse(null));
        LocalDate started = reader.date(START_DATE, DATE);
        LocalDate lastViewed = reader.date(LAST_VIEW_DATE, DATE);
        YearMonth period = period(reader, context.period());
        String contentName = reader.text(CONTENT_NAME);
        String contentType = reader.text(CONTENT_TYPE);
        if (reader.rejected()) {
            return reader.reject();
        }
        if (lastViewed == null) {
            reader.warning("NO_ACTIVITY_DATE", LAST_VIEW_DATE, "The row has no LastViewDate and stays out of interval totals.",
                    DiagnosticOutcomes.EXCLUDED_FROM_INTERVAL_TOTALS);
        }
        if (observedHours == null) {
            reader.info("OBSERVED_HOURS_MISSING", TOTAL_HOURS, "Observed hours are missing, not zero.",
                    DiagnosticOutcomes.KEPT_AS_MISSING);
        }
        if (observedHours != null && estimatedHours != null && observedHours.compareTo(estimatedHours) > 0) {
            reader.info("HOURS_ABOVE_DURATION", TOTAL_HOURS, "TotalHours is above the estimated ContentDuration.");
        }
        boolean completed = rawCompletion.compareTo(BigDecimal.ONE) == 0;
        String key = String.join("|", "pluralsight", email, contentId, period.toString());
        return reader.accept(new NormalizedActivity(
                ActivityProvider.PLURALSIGHT, key, email, email, contentId, contentName, contentType, null, null,
                new ActivityDates(null, null, started, lastViewed, null, lastViewed),
                completed, rawCompletion.multiply(HUNDRED), observedHours, estimatedHours,
                new FilePeriod(period.atDay(1), period.atEndOfMonth()), reader.sourceValues(), null));
    }

    private static BigDecimal completion(RowReader reader) {
        String raw = reader.text(COMPLETION);
        if (raw == null) {
            reader.error("MISSING_VALUE", COMPLETION, "The completion value is required.");
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(raw);
            if (value.signum() < 0 || value.compareTo(BigDecimal.ONE) > 0) {
                reader.error("COMPLETION_OUT_OF_RANGE", COMPLETION,
                        "CompletionPercentage uses the 0 to 1 scale; '" + raw + "' is out of range.");
                return null;
            }
            return value;
        } catch (NumberFormatException exception) {
            reader.error("INVALID_NUMBER", COMPLETION, "The value '" + raw + "' is not a number.");
            return null;
        }
    }

    private static BigDecimal totalHours(RowReader reader) {
        BigDecimal hours = reader.decimal(TOTAL_HOURS).orElse(null);
        if (hours != null && hours.signum() < 0) {
            reader.error("HOURS_OUT_OF_RANGE", TOTAL_HOURS, "TotalHours cannot be negative.");
            return null;
        }
        return hours;
    }

    private static YearMonth period(RowReader reader, FilePeriod filePeriod) {
        String year = reader.text(YEAR);
        String month = reader.text(MONTH);
        if (year != null && month != null) {
            try {
                return YearMonth.of(Integer.parseInt(year), Integer.parseInt(month));
            } catch (NumberFormatException | DateTimeException exception) {
                reader.error("INVALID_PERIOD", YEAR, "Year and Month do not form a valid period.");
                return null;
            }
        }
        if (filePeriod.start() != null) {
            reader.info("PERIOD_FROM_FILE_NAME", YEAR, "Year and Month are missing; the file name period is used.");
            return YearMonth.from(filePeriod.start());
        }
        reader.error("MISSING_VALUE", YEAR, "Year and Month are required.");
        return null;
    }
}
