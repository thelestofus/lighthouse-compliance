package com.lighthouse.compliance.calculation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "published_completion")
public class PublishedCompletion implements Persistable<UUID> {

    @Id
    @Column(name = "activity_id")
    private UUID activityId;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Transient
    private boolean fresh = true;

    public PublishedCompletion(UUID activityId, Instant publishedAt) {
        this.activityId = activityId;
        this.publishedAt = publishedAt;
    }

    @Override
    public UUID getId() {
        return activityId;
    }

    @Override
    public boolean isNew() {
        return fresh;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        this.fresh = false;
    }
}
