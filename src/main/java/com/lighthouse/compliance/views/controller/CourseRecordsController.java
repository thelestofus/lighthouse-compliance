package com.lighthouse.compliance.views.controller;

import com.lighthouse.compliance.views.service.CourseRecords;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CourseRecordsController {

    private final CourseRecords records;

    @GetMapping("/api/compliance/courses/{courseId}/records")
    @PreAuthorize("hasRole('TRAINING')")
    CourseRecords.Summary get(@RequestParam(required = false) UUID scenarioId, @PathVariable @Size(max = 40) String courseId,
            @RequestParam(defaultValue = "") @Size(max = 100) String provider,
            @RequestParam(defaultValue = "") @Size(max = 200) String contentId) {
        return records.get(scenarioId, courseId, provider, contentId);
    }
}
