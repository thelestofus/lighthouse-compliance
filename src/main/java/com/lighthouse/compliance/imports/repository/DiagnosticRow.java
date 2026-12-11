package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.Severity;
import java.util.UUID;

public interface DiagnosticRow {

    Long getId();

    UUID getFileId();

    String getFileName();

    Integer getRowNumber();

    Severity getSeverity();

    String getCode();

    String getColumnName();

    String getRawValue();

    String getOutcome();

    String getDetail();
}
