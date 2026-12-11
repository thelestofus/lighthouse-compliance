package com.lighthouse.compliance.imports.entity;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.domain.NormalizedActivity;
import com.lighthouse.compliance.platform.persistence.JsonMapConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "learning_activity")
public class LearningActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private ActivityProvider provider;

    @Column(name = "natural_key")
    private String naturalKey;

    @Column(name = "source_person_ref")
    private String sourcePersonRef;

    @Column(name = "source_email")
    private String sourceEmail;

    @Column(name = "content_id")
    private String contentId;

    @Column(name = "content_name")
    private String contentName;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "grouping_code")
    private String groupingCode;

    @Column(name = "session_label")
    private String sessionLabel;

    @Column(name = "registration_start")
    private LocalDate registrationStart;

    @Column(name = "registration_end")
    private LocalDate registrationEnd;

    @Column(name = "started_on")
    private LocalDate startedOn;

    @Column(name = "last_activity_on")
    private LocalDate lastActivityOn;

    private boolean completed;

    @Column(name = "completed_on")
    private LocalDate completedOn;

    @Column(name = "progress_percent", precision = 12, scale = 6)
    private BigDecimal progressPercent;

    @Column(name = "observed_hours", precision = 14, scale = 6)
    private BigDecimal observedHours;

    @Column(name = "estimated_hours", precision = 14, scale = 6)
    private BigDecimal estimatedHours;

    @Column(name = "activity_date")
    private LocalDate activityDate;

    @Column(name = "source_period_start")
    private LocalDate sourcePeriodStart;

    @Column(name = "source_period_end")
    private LocalDate sourcePeriodEnd;

    @Column(name = "source_values")
    @Convert(converter = JsonMapConverter.class)
    private Map<String, String> sourceValues;

    @Column(name = "request_id")
    private String requestId;

    @Column(name = "content_hash")
    private String contentHash;

    @Column(name = "identity_status")
    @Enumerated(EnumType.STRING)
    private IdentityStatus identityStatus;

    @Column(name = "first_file_id")
    private UUID firstFileId;

    @Column(name = "first_row_number")
    private int firstRowNumber;

    @Column(name = "last_file_id")
    private UUID lastFileId;

    @Column(name = "last_row_number")
    private int lastRowNumber;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    private long version;

    private LearningActivity(NormalizedActivity activity, UUID fileId, int rowNumber, Instant now) {
        this.provider = activity.provider();
        this.naturalKey = activity.naturalKey();
        this.identityStatus = IdentityStatus.PENDING;
        this.firstFileId = fileId;
        this.firstRowNumber = rowNumber;
        this.createdAt = now;
        apply(activity, fileId, rowNumber, now);
    }

    public static LearningActivity create(NormalizedActivity activity, UUID fileId, int rowNumber, Instant now) {
        return new LearningActivity(activity, fileId, rowNumber, now);
    }

    public void apply(NormalizedActivity activity, UUID fileId, int rowNumber, Instant now) {
        this.sourcePersonRef = activity.sourcePersonRef();
        this.sourceEmail = activity.sourceEmail();
        this.contentId = activity.contentId();
        this.contentName = activity.contentName();
        this.contentType = activity.contentType();
        this.groupingCode = activity.groupingCode();
        this.sessionLabel = activity.sessionLabel();
        this.registrationStart = activity.dates().registrationStart();
        this.registrationEnd = activity.dates().registrationEnd();
        this.startedOn = activity.dates().startedOn();
        this.lastActivityOn = activity.dates().lastActivityOn();
        this.completed = activity.completed();
        this.completedOn = activity.dates().completedOn();
        this.progressPercent = activity.progressPercent();
        this.observedHours = activity.observedHours();
        this.estimatedHours = activity.estimatedHours();
        this.activityDate = activity.dates().activityDate();
        this.sourcePeriodStart = activity.sourcePeriod().start();
        this.sourcePeriodEnd = activity.sourcePeriod().end();
        this.sourceValues = activity.sourceValues();
        this.requestId = activity.requestId();
        this.contentHash = activity.contentHash();
        this.lastFileId = fileId;
        this.lastRowNumber = rowNumber;
        this.updatedAt = now;
    }
}
