package com.lighthouse.compliance.acceptance.domain;

import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.CaseView;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunView;
import com.lighthouse.compliance.ifcam.domain.CsvFile;
import java.util.List;

public final class AcceptanceReportCsv {

    private static final char DELIMITER = ',';
    private static final String FORMULA_STARTS = "=+-@\t\r";
    private static final List<String> HEADER = List.of("CaseID", "Result", "Role", "Observed outcome", "Evidence", "Executed at");

    private AcceptanceReportCsv() {
    }

    public static byte[] write(RunView run) {
        return CsvFile.bytes(DELIMITER, HEADER, run.cases().stream().map(item -> row(run, item)).toList());
    }

    private static List<String> row(RunView run, CaseView item) {
        String executedAt = item.result() == AcceptanceResult.NOT_EXECUTED ? "" : run.executedAt().toString();
        return List.of(item.caseId(), item.result().name(), inert(item.role()), inert(item.observed()), inert(item.evidence()),
                executedAt);
    }

    private static String inert(String value) {
        return !value.isEmpty() && FORMULA_STARTS.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
    }
}
