package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.imports.domain.DatasetType;
import com.lighthouse.compliance.imports.entity.FileStatus;
import com.lighthouse.compliance.imports.entity.ImportFile;
import com.lighthouse.compliance.imports.repository.ImportFileRepository;
import com.lighthouse.compliance.views.dto.TrainingViews.DashboardCoverage;
import com.lighthouse.compliance.views.dto.TrainingViews.DateRange;
import java.time.YearMonth;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CoverageReader {

    private final ImportFileRepository files;

    public DashboardCoverage coverage() {
        return new DashboardCoverage(
                latest(DatasetType.IFCAM_ACTIVITY).map(ImportFile::getPeriodEnd).orElse(null),
                latest(DatasetType.LINKEDIN_ACTIVITY).map(file -> new DateRange(file.getPeriodStart(), file.getPeriodEnd())).orElse(null),
                latest(DatasetType.PLURALSIGHT_ACTIVITY).map(ImportFile::getPeriodStart).map(YearMonth::from).map(YearMonth::toString)
                        .orElse(null));
    }

    private Optional<ImportFile> latest(DatasetType datasetType) {
        return files.findFirstByDatasetTypeAndStatusOrderByProcessedAtDesc(datasetType, FileStatus.PROCESSED);
    }
}
