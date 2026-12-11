package com.lighthouse.compliance.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public final class Xlsx {

    private Xlsx() {
    }

    public static byte[] workbook(String sheetName, List<List<Object>> rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            for (int index = 0; index < rows.size(); index++) {
                fill(sheet.createRow(index), rows.get(index));
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static byte[] workbookWithBlankRow(String sheetName, List<Object> header, List<Object> row) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            fill(sheet.createRow(0), header);
            fill(sheet.createRow(1), row);
            sheet.createRow(2).createCell(0).setBlank();
            fill(sheet.createRow(4), row);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static void fill(Row row, List<Object> values) {
        for (int index = 0; index < values.size(); index++) {
            Object value = values.get(index);
            if (value instanceof Boolean flag) {
                row.createCell(index).setCellValue(flag);
            } else if (value instanceof Number number) {
                row.createCell(index).setCellValue(number.doubleValue());
            } else if (value != null) {
                row.createCell(index).setCellValue(value.toString());
            }
        }
    }
}
