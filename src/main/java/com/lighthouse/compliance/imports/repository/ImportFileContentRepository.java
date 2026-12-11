package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.entity.ImportFileContent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportFileContentRepository extends JpaRepository<ImportFileContent, UUID> {
}
