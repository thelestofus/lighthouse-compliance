package com.lighthouse.compliance.projection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "assignment_projection")
public class AssignmentProjection {

    @Id
    @Column(name = "assignment_id")
    private String assignmentId;

    @Column(name = "person_id")
    private String personId;

    @Column(name = "email_key")
    private String emailKey;

    @Column(name = "course_id")
    private String courseId;

    private String type;

    @Column(name = "assigned_date")
    private LocalDate assignedDate;

    @Column(name = "target_date")
    private LocalDate targetDate;

    private String state;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public AssignmentProjection(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public void apply(String personId, String emailKey, String courseId, String type, LocalDate assignedDate,
            LocalDate targetDate, String state, UUID eventId, Instant updatedAt) {
        this.personId = personId;
        this.emailKey = emailKey;
        this.courseId = courseId;
        this.type = type;
        this.assignedDate = assignedDate;
        this.targetDate = targetDate;
        this.state = state;
        this.eventId = eventId;
        this.updatedAt = updatedAt;
    }
}
