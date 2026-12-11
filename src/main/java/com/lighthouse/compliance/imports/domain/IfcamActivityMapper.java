package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.CODE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.EMAIL;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.ESTIMATED_MINUTES;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.EXTERNAL_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.FIRST_COMPLETION_DATE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.FIRST_COMPLETION_DATE_TIME;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.GROUPING_CODE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.LAST_ACCESS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.MINUTES_SPENT;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.PROGRESS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.REGISTRATION_END;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.REGISTRATION_START;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.SESSION;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.SUCCESS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.IfcamColumns.TITLE;

import com.lighthouse.compliance.imports.domain.NormalizedActivity.ActivityDates;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

public final class IfcamActivityMapper implements ActivityRowMapper {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private static final BigDecimal FULL_PROGRESS = BigDecimal.valueOf(100);
    private static final int HOURS_SCALE = 6;

    @Override
    public ActivityProvider provider() {
        return ActivityProvider.IFCAM;
    }

    @Override
    public MappedRow map(CsvRow row, FileContext context) {
        RowReader reader = new RowReader(row);
        String externalId = reader.required(EXTERNAL_ID);
        String code = reader.required(CODE);
        String email = optionalEmail(reader);
        LocalDate registrationStart = reader.date(REGISTRATION_START, DATE);
        LocalDate registrationEnd = reader.date(REGISTRATION_END, DATE);
        LocalDate completionWithTime = reader.dateOfDateTime(FIRST_COMPLETION_DATE_TIME, DATE_TIME);
        LocalDate completionDate = reader.date(FIRST_COMPLETION_DATE, DATE);
        LocalDate lastAccess = reader.date(LAST_ACCESS, DATE);
        String success = reader.text(SUCCESS);
        BigDecimal progress = progress(reader);
        BigDecimal minutes = minutesSpent(reader, context.minutesComma());
        BigDecimal estimatedMinutes = reader.decimal(ESTIMATED_MINUTES).orElse(null);
        String title = reader.text(TITLE);
        String groupingCode = reader.text(GROUPING_CODE);
        String session = reader.text(SESSION);
        BigDecimal observedHours = reader.withinHoursColumn(MINUTES_SPENT, toHours(minutes));
        BigDecimal estimatedHours = reader.withinHoursColumn(ESTIMATED_MINUTES, toHours(estimatedMinutes));
        if (reader.rejected()) {
            return reader.reject();
        }
        LocalDate completedOn = completionWithTime != null ? completionWithTime : completionDate;
        if (completionWithTime != null && completionDate != null && !completionWithTime.equals(completionDate)) {
            reader.info("COMPLETION_DATES_DIFFER", FIRST_COMPLETION_DATE,
                    "The first completion date-time is used; the date-only column differs.",
                    DiagnosticOutcomes.DATE_TIME_WINS);
        }
        checkCompletionEvidence(reader, completedOn, success, progress);
        LocalDate activityDate = Stream.of(lastAccess, completedOn, registrationStart)
                .filter(Objects::nonNull).findFirst().orElse(null);
        if (activityDate == null) {
            reader.warning("NO_ACTIVITY_DATE", null, "The row has no date and stays out of interval totals.",
                    DiagnosticOutcomes.EXCLUDED_FROM_INTERVAL_TOTALS);
        }
        if (minutes == null) {
            reader.info("OBSERVED_HOURS_MISSING", MINUTES_SPENT, "Observed hours are missing, not zero.",
                    DiagnosticOutcomes.KEPT_AS_MISSING);
        }
        String key = String.join("|", "ifcam", externalId, code, Objects.toString(registrationStart, ""));
        return reader.accept(new NormalizedActivity(
                ActivityProvider.IFCAM, key, externalId, email, code, title, "Course", groupingCode, session,
                new ActivityDates(registrationStart, registrationEnd, registrationStart, lastAccess, completedOn, activityDate),
                completedOn != null, progress, observedHours, estimatedHours, context.period(),
                reader.sourceValues(), null));
    }

    private static String optionalEmail(RowReader reader) {
        String email = reader.text(EMAIL);
        if (email == null) {
            reader.warning("MISSING_EMAIL", EMAIL, "The identity cannot be resolved without an email address.");
            return null;
        }
        return email.toLowerCase(Locale.ROOT);
    }

    private static BigDecimal progress(RowReader reader) {
        BigDecimal value = reader.decimal(PROGRESS).orElse(null);
        if (value != null && (value.signum() < 0 || value.compareTo(FULL_PROGRESS) > 0)) {
            reader.error("PROGRESS_OUT_OF_RANGE", PROGRESS, "Progression % must be between 0 and 100.");
            return null;
        }
        return value;
    }

    private static BigDecimal minutesSpent(RowReader reader, IfcamMinutesComma comma) {
        String raw = reader.text(MINUTES_SPENT);
        if (raw == null) {
            return null;
        }
        String normalized = raw;
        if (raw.contains(",")) {
            normalized = comma == IfcamMinutesComma.THOUSANDS_SEPARATOR ? raw.replace(",", "") : raw.replace(',', '.');
            reader.warning("MINUTES_COMMA_INTERPRETED", MINUTES_SPENT,
                    "Read '" + raw + "' as " + normalized + " minutes (" + comma.name().toLowerCase(Locale.ROOT) + ").",
                    raw, comma == IfcamMinutesComma.THOUSANDS_SEPARATOR ? DiagnosticOutcomes.READ_AS_THOUSANDS
                            : DiagnosticOutcomes.READ_AS_DECIMAL);
        }
        try {
            BigDecimal minutes = new BigDecimal(normalized);
            if (minutes.signum() < 0) {
                reader.ignored("INVALID_NUMBER", MINUTES_SPENT, "Negative minutes are ignored.", raw);
                return null;
            }
            return minutes;
        } catch (NumberFormatException exception) {
            reader.ignored("INVALID_NUMBER", MINUTES_SPENT, "The value '" + raw + "' is not a number.", raw);
            return null;
        }
    }

    private static void checkCompletionEvidence(RowReader reader, LocalDate completedOn, String success, BigDecimal progress) {
        boolean successYes = "yes".equalsIgnoreCase(success);
        boolean fullProgress = progress != null && progress.compareTo(FULL_PROGRESS) == 0;
        if (completedOn == null && (successYes || fullProgress)) {
            reader.info("COMPLETION_EVIDENCE_CONFLICT", FIRST_COMPLETION_DATE_TIME,
                    "Success or progress suggest completion, but there is no first completion date; not completed.",
                    DiagnosticOutcomes.COMPLETION_DATE_WINS);
        }
        if (completedOn != null && (!successYes || !fullProgress)) {
            reader.info("COMPLETION_EVIDENCE_CONFLICT", FIRST_COMPLETION_DATE_TIME,
                    "The first completion date wins over Success and progress; completed.",
                    DiagnosticOutcomes.COMPLETION_DATE_WINS);
        }
    }

    private static BigDecimal toHours(BigDecimal minutes) {
        return minutes == null ? null : minutes.divide(MINUTES_PER_HOUR, HOURS_SCALE, RoundingMode.HALF_UP);
    }
}
