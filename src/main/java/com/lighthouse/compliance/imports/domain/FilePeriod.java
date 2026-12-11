package com.lighthouse.compliance.imports.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record FilePeriod(LocalDate start, LocalDate end) {

    private static final Pattern LINKEDIN_RANGE = Pattern.compile("(\\d{1,2}[A-Za-z]{3}\\d{4})-(\\d{1,2}[A-Za-z]{3}\\d{4})");
    private static final Pattern YEAR_MONTH = Pattern.compile("_(\\d{4})(\\d{2})(?:\\D|$)");
    private static final Pattern EXTRACTION_DATE = Pattern.compile("^(\\d{8})_");
    private static final DateTimeFormatter LINKEDIN_DATE = DateTimeFormatter.ofPattern("dMMMuuuu", Locale.ENGLISH);
    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    public static FilePeriod none() {
        return new FilePeriod(null, null);
    }

    public static FilePeriod fromFileName(ActivityProvider provider, String fileName) {
        try {
            return switch (provider) {
                case LINKEDIN_LEARNING -> linkedIn(fileName).orElseGet(FilePeriod::none);
                case PLURALSIGHT -> yearMonth(fileName).orElseGet(FilePeriod::none);
                case IFCAM -> extractionDate(fileName).orElseGet(FilePeriod::none);
                case SUPPLEMENTARY -> none();
            };
        } catch (DateTimeParseException exception) {
            return none();
        }
    }

    public boolean known() {
        return start != null || end != null;
    }

    public String label() {
        return (start == null ? "" : start.toString()) + ".." + (end == null ? "" : end.toString());
    }

    private static Optional<FilePeriod> linkedIn(String fileName) {
        Matcher matcher = LINKEDIN_RANGE.matcher(fileName);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(new FilePeriod(
                LocalDate.parse(capitalized(matcher.group(1)), LINKEDIN_DATE),
                LocalDate.parse(capitalized(matcher.group(2)), LINKEDIN_DATE)));
    }

    private static Optional<FilePeriod> yearMonth(String fileName) {
        Matcher matcher = YEAR_MONTH.matcher(fileName);
        if (!matcher.find()) {
            return Optional.empty();
        }
        int month = Integer.parseInt(matcher.group(2));
        if (month < 1 || month > 12) {
            return Optional.empty();
        }
        YearMonth period = YearMonth.of(Integer.parseInt(matcher.group(1)), month);
        return Optional.of(new FilePeriod(period.atDay(1), period.atEndOfMonth()));
    }

    private static Optional<FilePeriod> extractionDate(String fileName) {
        Matcher matcher = EXTRACTION_DATE.matcher(fileName);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(new FilePeriod(null, LocalDate.parse(matcher.group(1), COMPACT_DATE)));
    }

    private static String capitalized(String value) {
        int monthStart = value.length() - 7;
        return value.substring(0, monthStart)
                + Character.toUpperCase(value.charAt(monthStart))
                + value.substring(monthStart + 1, monthStart + 3).toLowerCase(Locale.ENGLISH)
                + value.substring(monthStart + 3);
    }
}
