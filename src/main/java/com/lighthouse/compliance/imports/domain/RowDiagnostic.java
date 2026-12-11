package com.lighthouse.compliance.imports.domain;

public record RowDiagnostic(Integer rowNumber, Severity severity, String code, String column, String detail,
        String rawValue, String outcome) {

    public static RowDiagnostic fileLevel(Severity severity, String code, String outcome, String detail) {
        return new RowDiagnostic(null, severity, code, null, detail, null, outcome);
    }

    public static RowDiagnostic ofRow(int rowNumber, Severity severity, String code, String column, String detail) {
        return new RowDiagnostic(rowNumber, severity, code, column, detail, null, null);
    }
}
