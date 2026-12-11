package com.lighthouse.compliance.imports.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "import_file_content")
public class ImportFileContent {

    @Id
    @Column(name = "file_id")
    private UUID id;

    @Column(name = "content")
    private byte[] content;

    public ImportFileContent(UUID fileId, byte[] content) {
        this.id = fileId;
        this.content = content;
    }
}
