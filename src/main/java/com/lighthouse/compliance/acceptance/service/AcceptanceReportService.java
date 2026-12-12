package com.lighthouse.compliance.acceptance.service;

import com.lighthouse.compliance.acceptance.domain.AcceptanceReportCsv;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.Report;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunView;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AcceptanceReportService {

    private final AcceptanceRunService runs;

    public Report latest() {
        RunView run = runs.latest();
        String date = run.executedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
        return new Report("acceptance-report-" + date + ".csv", AcceptanceReportCsv.write(run));
    }
}
