package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.Severity;
import java.util.UUID;

public interface SeverityCount {

    UUID getFileId();

    Severity getSeverity();

    long getTotal();
}
