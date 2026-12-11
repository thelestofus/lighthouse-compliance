package com.lighthouse.compliance.platform.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "stored_file")
public class StoredFile {

    @Id
    @Column(name = "key")
    private String key;

    private byte[] content;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "size_bytes")
    private long sizeBytes;

    private String sha256;

    @Column(name = "created_at")
    private Instant createdAt;

    public StoredFile(String key, byte[] content, String contentType, String sha256, Instant now) {
        this.key = key;
        this.createdAt = now;
        replace(content, contentType, sha256);
    }

    public void replace(byte[] content, String contentType, String sha256) {
        this.content = content;
        this.contentType = contentType;
        this.sizeBytes = content.length;
        this.sha256 = sha256;
    }
}
