package com.lighthouse.compliance.ifcam.domain;

import java.util.List;

public final class DirectoryCsv {

    private static final char DELIMITER = ';';

    private DirectoryCsv() {
    }

    public static byte[] write(List<DirectoryRow> rows) {
        return CsvFile.bytes(DELIMITER, DirectoryColumns.ALL,
                rows.stream().map(row -> DirectoryColumns.ALL.stream().map(row::get).toList()).toList());
    }
}
