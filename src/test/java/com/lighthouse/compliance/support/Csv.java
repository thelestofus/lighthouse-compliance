package com.lighthouse.compliance.support;

import com.lighthouse.compliance.imports.domain.CsvRow;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class Csv {

    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private Csv() {
    }

    public static CsvRow row(int rowNumber, String... columnsAndValues) {
        Map<String, String> values = new HashMap<>();
        for (int index = 0; index < columnsAndValues.length; index += 2) {
            values.put(columnsAndValues[index], columnsAndValues[index + 1]);
        }
        return new CsvRow(rowNumber, values);
    }

    public static byte[] withBom(String text) {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[BOM.length + body.length];
        System.arraycopy(BOM, 0, result, 0, BOM.length);
        System.arraycopy(body, 0, result, BOM.length, body.length);
        return result;
    }

    public static byte[] plain(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
