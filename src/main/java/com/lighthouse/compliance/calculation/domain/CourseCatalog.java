package com.lighthouse.compliance.calculation.domain;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CourseCatalog {

    private static final String IFCAM = "IFCAM";
    private static final String LINKEDIN = "LinkedIn";
    private static final String PLURALSIGHT = "Pluralsight";

    private final Map<String, BigDecimal> durationByCourse = new HashMap<>();
    private final Map<String, String> courseByContent = new HashMap<>();
    private final Map<String, PiforMapping> mappingByCode = new HashMap<>();

    public CourseCatalog(List<Map<String, String>> catalogueRows, List<Map<String, String>> mappingRows, List<CourseInput> courses) {
        catalogueRows.forEach(this::addCourse);
        courses.forEach(this::overrideCourse);
        mappingRows.forEach(this::addMapping);
    }

    public Optional<BigDecimal> durationHours(String courseId) {
        return Optional.ofNullable(durationByCourse.get(courseId));
    }

    public Optional<PiforMapping> mapping(String piforCode) {
        return Optional.ofNullable(mappingByCode.get(piforCode));
    }

    public Optional<String> courseOf(ActivityInput activity) {
        return switch (activity.provider()) {
            case IFCAM -> lookup(IFCAM, activity.groupingCode());
            case LINKEDIN_LEARNING -> lookup(LINKEDIN, activity.contentId());
            case PLURALSIGHT -> lookup(PLURALSIGHT, activity.contentId());
            case SUPPLEMENTARY -> Optional.ofNullable(activity.courseId()).filter(course -> !course.isBlank());
        };
    }

    private Optional<String> lookup(String provider, String contentId) {
        return Optional.ofNullable(courseByContent.get(contentKey(provider, contentId)));
    }

    private void addCourse(Map<String, String> row) {
        String course = value(row, "CourseID");
        courseByContent.put(contentKey(value(row, "Provider"), value(row, "ProviderContentID")), course);
        duration(value(row, "DurationHours")).ifPresent(hours -> durationByCourse.put(course, hours));
    }

    private void overrideCourse(CourseInput course) {
        courseByContent.put(contentKey(course.provider(), course.providerContentId()), course.courseId());
        course.durationHours().ifPresentOrElse(hours -> durationByCourse.put(course.courseId(), hours),
                () -> durationByCourse.remove(course.courseId()));
    }

    private void addMapping(Map<String, String> row) {
        try {
            mappingByCode.put(value(row, "PIFORCode"), new PiforMapping(value(row, "CourseID"),
                    value(row, "ProviderContentID"), Integer.parseInt(value(row, "InitialDeadlineDays"))));
        } catch (NumberFormatException exception) {
            mappingByCode.remove(value(row, "PIFORCode"));
        }
    }

    private static Optional<BigDecimal> duration(String text) {
        try {
            return Optional.of(new BigDecimal(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static String contentKey(String provider, String contentId) {
        return provider + "|" + (contentId == null ? "" : contentId.strip());
    }

    private static String value(Map<String, String> row, String column) {
        String value = row.get(column);
        return value == null ? "" : value.strip();
    }
}
