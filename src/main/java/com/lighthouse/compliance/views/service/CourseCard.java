package com.lighthouse.compliance.views.service;

import java.util.UUID;

public record CourseCard(String courseId, String title, String provider, UUID recordId, int catalogueRow) {
}
