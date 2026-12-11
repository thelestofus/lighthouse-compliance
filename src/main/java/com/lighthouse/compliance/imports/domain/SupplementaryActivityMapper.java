package com.lighthouse.compliance.imports.domain;

import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.ACTIVITY_DATE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.ACTIVITY_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.COMPLETION_DATE;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.CONTENT_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.COURSE_ID;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.EMAIL;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.HOURS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.PROGRESS;
import static com.lighthouse.compliance.imports.domain.ProviderFormats.SupplementaryColumns.REQUEST_ID;

import com.lighthouse.compliance.imports.domain.NormalizedActivity.ActivityDates;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.stream.Stream;

public final class SupplementaryActivityMapper implements ActivityRowMapper {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final BigDecimal FULL_PROGRESS = BigDecimal.valueOf(100);

    @Override
    public ActivityProvider provider() {
        return ActivityProvider.SUPPLEMENTARY;
    }

    @Override
    public MappedRow map(CsvRow row, FileContext context) {
        RowReader reader = new RowReader(row);
        String activityId = reader.required(ACTIVITY_ID);
        String email = reader.email(EMAIL);
        String contentId = contentId(reader);
        BigDecimal progress = reader.withinPercentColumn(PROGRESS, reader.decimal(PROGRESS).orElse(null));
        LocalDate completionDate = reader.date(COMPLETION_DATE, DATE);
        LocalDate activityDate = reader.date(ACTIVITY_DATE, DATE);
        BigDecimal hours = reader.withinHoursColumn(HOURS, reader.decimal(HOURS).orElse(null));
        String requestId = reader.text(REQUEST_ID);
        if (reader.rejected()) {
            return reader.reject();
        }
        if (hours == null) {
            reader.info("OBSERVED_HOURS_MISSING", HOURS, "Observed hours are missing, not zero.",
                    DiagnosticOutcomes.KEPT_AS_MISSING);
        }
        boolean completed = completionDate != null
                || (progress != null && progress.compareTo(FULL_PROGRESS) == 0);
        LocalDate effectiveDate = Stream.of(activityDate, completionDate).filter(Objects::nonNull).findFirst().orElse(null);
        return reader.accept(new NormalizedActivity(
                ActivityProvider.SUPPLEMENTARY, "supplementary|" + activityId, email, email, contentId, null, null, null,
                null, new ActivityDates(null, null, null, null, completionDate, effectiveDate),
                completed, progress, hours, null, context.period(), reader.sourceValues(), requestId));
    }

    private static String contentId(RowReader reader) {
        String contentId = reader.text(CONTENT_ID);
        String courseId = reader.text(COURSE_ID);
        if (contentId == null && courseId == null) {
            reader.error("MISSING_VALUE", CONTENT_ID, "ProviderContentID or CourseID is required.");
        }
        return contentId != null ? contentId : courseId;
    }
}
