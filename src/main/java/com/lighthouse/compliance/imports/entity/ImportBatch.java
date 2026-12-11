package com.lighthouse.compliance.imports.entity;

import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "import_batch")
public class ImportBatch {

    private static final int MAX_RECLAIMS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private BatchStatus status;

    @Column(name = "requested_by_subject")
    private String requestedBySubject;

    @Column(name = "requested_by_username")
    private String requestedByUsername;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "files_total")
    private int filesTotal;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "heartbeat_at")
    private Instant heartbeatAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "failure_class")
    private String failureClass;

    @Column(name = "claim_token")
    private UUID claimToken;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "claim_attempts")
    private int claimAttempts;

    @Version
    private long version;

    private ImportBatch(AuthenticatedUser user, String correlationId, int filesTotal, Instant now) {
        this.status = BatchStatus.QUEUED;
        this.requestedBySubject = user.subject();
        this.requestedByUsername = user.username();
        this.correlationId = correlationId;
        this.filesTotal = filesTotal;
        this.createdAt = now;
    }

    public static ImportBatch queued(AuthenticatedUser user, String correlationId, int filesTotal, Instant now) {
        return new ImportBatch(user, correlationId, filesTotal, now);
    }

    public void claim(Instant now, UUID token) {
        this.status = BatchStatus.RUNNING;
        this.startedAt = now;
        this.heartbeatAt = now;
        this.claimToken = token;
        this.claimedAt = now;
        this.claimAttempts++;
    }

    public boolean ownedBy(UUID token) {
        return status == BatchStatus.RUNNING && token.equals(claimToken);
    }

    public boolean reclaimsExhausted() {
        return status == BatchStatus.RUNNING && claimAttempts > MAX_RECLAIMS;
    }

    public void heartbeat(Instant now) {
        this.heartbeatAt = now;
    }

    public void complete(Instant now) {
        this.status = BatchStatus.COMPLETED;
        this.heartbeatAt = now;
        this.finishedAt = now;
    }

    public void fail(Instant now, String failureClass) {
        this.status = BatchStatus.FAILED;
        this.heartbeatAt = now;
        this.finishedAt = now;
        this.failureClass = failureClass;
    }
}
