package com.lighthouse.compliance.imports.domain;

import java.util.Arrays;
import java.util.Collection;

public final class TabularFileReader {

    private static final byte[] ZIP_SIGNATURE = {'P', 'K', 3, 4};

    private TabularFileReader() {
    }

    public static ParsedFile read(byte[] content) {
        return isXlsx(content) ? XlsxFileReader.read(content) : CsvFileReader.read(content);
    }

    static void requireColumns(DatasetType type, Collection<String> header) {
        var missing = type.missingColumns(header);
        if (!missing.isEmpty()) {
            throw new FileRejectedException("MISSING_COLUMNS", "Missing columns: " + String.join(", ", missing));
        }
    }

    private static boolean isXlsx(byte[] content) {
        return content.length >= ZIP_SIGNATURE.length
                && Arrays.equals(content, 0, ZIP_SIGNATURE.length, ZIP_SIGNATURE, 0, ZIP_SIGNATURE.length);
    }
}
