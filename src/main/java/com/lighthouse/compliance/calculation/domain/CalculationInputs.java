package com.lighthouse.compliance.calculation.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record CalculationInputs(
        List<Map<String, String>> hrRows,
        List<MovementInput> movements,
        List<Map<String, String>> contractHistory,
        Set<String> supportedBusinessUnits,
        List<Map<String, String>> piforGroupRows,
        List<Map<String, String>> catalogueRows,
        List<Map<String, String>> mappingRows,
        List<CourseInput> courses,
        List<ActivityInput> activities,
        List<AssignmentInput> assignments,
        List<CertificationInput> certifications,
        List<RequestInput> requests) {
}
