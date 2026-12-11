package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.entity.SourceOutcome;
import java.util.UUID;

public interface SourceRef {

    UUID getOwnerId();

    UUID getBatchId();

    UUID getFileId();

    String getFileName();

    int getRowNumber();

    SourceOutcome getOutcome();
}
