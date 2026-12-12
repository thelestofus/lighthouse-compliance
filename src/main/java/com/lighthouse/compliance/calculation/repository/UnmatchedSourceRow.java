package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.ResolutionStatus;
import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface UnmatchedSourceRow {

    UUID getFileId();

    String getFileName();

    int getRowNumber();

    ResolutionStatus getStatus();

    ActivityProvider getProvider();

    String getSourceEmail();

    String getContentId();

    String getContentName();

    LocalDate getActivityDate();

    BigDecimal getObservedHours();

    boolean isCompleted();
}
