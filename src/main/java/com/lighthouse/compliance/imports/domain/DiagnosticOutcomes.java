package com.lighthouse.compliance.imports.domain;

public final class DiagnosticOutcomes {

    public static final String READ_AS_THOUSANDS = "READ_AS_THOUSANDS";
    public static final String READ_AS_DECIMAL = "READ_AS_DECIMAL";
    public static final String COMPLETION_DATE_WINS = "COMPLETION_DATE_WINS";
    public static final String DATE_TIME_WINS = "DATE_TIME_WINS";
    public static final String KEPT_AS_MISSING = "KEPT_AS_MISSING";
    public static final String EXCLUDED_FROM_INTERVAL_TOTALS = "EXCLUDED_FROM_INTERVAL_TOTALS";
    public static final String IGNORED = "IGNORED";
    public static final String ROW_REJECTED = "ROW_REJECTED";
    public static final String KEPT_AS_SEPARATE_ATTEMPT = "KEPT_AS_SEPARATE_ATTEMPT";
    public static final String PERIOD_UNKNOWN = "PERIOD_UNKNOWN";
    public static final String FILE_REJECTED = "FILE_REJECTED";

    private DiagnosticOutcomes() {
    }
}
