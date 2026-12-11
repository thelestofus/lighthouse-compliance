package com.lighthouse.compliance.imports.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

final class XlsxSheetHandler extends DefaultHandler {

    private final Predicate<XlsxRow> rowSink;
    private final XlsxCellConverter converter;
    private final StringBuilder text = new StringBuilder();
    private Map<Integer, String> cells;
    private List<Integer> errorColumns;
    private int rowNumber;
    private int column;
    private int styleIndex;
    private String cellType;
    private boolean readingText;
    private boolean inPhonetic;

    XlsxSheetHandler(Predicate<XlsxRow> rowSink, XlsxCellConverter converter) {
        this.rowSink = rowSink;
        this.converter = converter;
    }

    @Override
    public void startElement(String uri, String localName, String qName, Attributes attributes) {
        switch (localName) {
            case "row" -> startRow(attributes.getValue("r"));
            case "c" -> startCell(attributes);
            case "v" -> readingText = true;
            case "rPh" -> inPhonetic = true;
            case "t" -> readingText = !inPhonetic;
            default -> {
            }
        }
    }

    @Override
    public void characters(char[] chars, int start, int length) {
        if (readingText) {
            text.append(chars, start, length);
        }
    }

    @Override
    public void endElement(String uri, String localName, String qName) throws SAXException {
        switch (localName) {
            case "v", "t" -> readingText = false;
            case "rPh" -> inPhonetic = false;
            case "c" -> endCell();
            case "row" -> endRow();
            default -> {
            }
        }
    }

    private void startRow(String reference) {
        rowNumber = reference == null ? rowNumber + 1 : Integer.parseInt(reference);
        cells = new HashMap<>();
        errorColumns = new ArrayList<>();
        column = -1;
    }

    private void startCell(Attributes attributes) {
        String reference = attributes.getValue("r");
        column = reference == null ? column + 1 : columnIndex(reference);
        cellType = attributes.getValue("t") == null ? "n" : attributes.getValue("t");
        String style = attributes.getValue("s");
        styleIndex = style == null ? 0 : Integer.parseInt(style);
        text.setLength(0);
    }

    private void endCell() {
        if ("e".equals(cellType)) {
            errorColumns.add(column);
            return;
        }
        String value = converter.convert(cellType, text.isEmpty() ? null : text.toString(), styleIndex);
        if (value != null) {
            cells.put(column, value);
        }
    }

    private void endRow() throws SAXException {
        if (!rowSink.test(new XlsxRow(rowNumber, cells, errorColumns))) {
            throw new StopReading();
        }
    }

    static final class StopReading extends SAXException {
    }

    private static int columnIndex(String reference) {
        int index = 0;
        for (int position = 0; position < reference.length() && Character.isLetter(reference.charAt(position)); position++) {
            index = index * 26 + (Character.toUpperCase(reference.charAt(position)) - 'A' + 1);
        }
        return index - 1;
    }
}
