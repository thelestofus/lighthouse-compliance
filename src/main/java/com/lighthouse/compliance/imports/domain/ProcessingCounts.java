package com.lighthouse.compliance.imports.domain;

public record ProcessingCounts(int rowsRead, int created, int updated, int unchanged, int rejected, int rowsWithWarnings) {

    public static ProcessingCounts none() {
        return new ProcessingCounts(0, 0, 0, 0, 0, 0);
    }

    public ProcessingCounts plus(ProcessingCounts other) {
        return new ProcessingCounts(rowsRead + other.rowsRead, created + other.created, updated + other.updated,
                unchanged + other.unchanged, rejected + other.rejected, rowsWithWarnings + other.rowsWithWarnings);
    }
}
