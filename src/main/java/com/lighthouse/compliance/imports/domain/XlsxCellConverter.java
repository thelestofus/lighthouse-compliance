package com.lighthouse.compliance.imports.domain;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.model.SharedStrings;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;

final class XlsxCellConverter {

    private final SharedStrings sharedStrings;
    private final StylesTable styles;
    private final Map<Integer, Boolean> dateStyles = new HashMap<>();

    XlsxCellConverter(SharedStrings sharedStrings, StylesTable styles) {
        this.sharedStrings = sharedStrings;
        this.styles = styles;
    }

    String convert(String type, String raw, int styleIndex) {
        if (raw == null) {
            return null;
        }
        return switch (type) {
            case "s" -> sharedStrings.getItemAt(Integer.parseInt(raw.strip())).getString();
            case "b" -> Boolean.toString("1".equals(raw.strip()));
            case "inlineStr", "str", "d" -> raw;
            default -> number(raw, styleIndex);
        };
    }

    private String number(String raw, int styleIndex) {
        String text = raw.strip();
        if (text.isEmpty()) {
            return null;
        }
        if (isDateStyle(styleIndex)) {
            return DateUtil.getLocalDateTime(Double.parseDouble(text)).toLocalDate().toString();
        }
        return new BigDecimal(text).stripTrailingZeros().toPlainString();
    }

    private boolean isDateStyle(int styleIndex) {
        return dateStyles.computeIfAbsent(styleIndex, index -> {
            XSSFCellStyle style = styles.getStyleAt(index);
            return DateUtil.isADateFormat(style.getDataFormat(), style.getDataFormatString());
        });
    }
}
