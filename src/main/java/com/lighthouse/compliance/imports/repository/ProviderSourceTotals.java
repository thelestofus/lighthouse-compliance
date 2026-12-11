package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import java.time.Instant;

public interface ProviderSourceTotals {

    ActivityProvider getProvider();

    long getSourceRows();

    Instant getLastImportedAt();
}
