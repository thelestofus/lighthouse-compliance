package com.lighthouse.compliance.projection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "course_projection")
public class CourseProjection {

    @Id
    @Column(name = "course_id")
    private String courseId;

    private String title;

    private String provider;

    @Column(name = "provider_content_id")
    private String providerContentId;

    private String category;

    @Column(name = "duration_hours")
    private BigDecimal durationHours;

    private boolean active;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public CourseProjection(String courseId) {
        this.courseId = courseId;
    }

    public void apply(String title, String provider, String providerContentId, String category, BigDecimal durationHours,
            boolean active, UUID eventId, Instant updatedAt) {
        this.title = title;
        this.provider = provider;
        this.providerContentId = providerContentId;
        this.category = category;
        this.durationHours = durationHours;
        this.active = active;
        this.eventId = eventId;
        this.updatedAt = updatedAt;
    }
}
