package com.lighthouse.compliance.imports.domain;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Optional;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

final class XlsxFileReader {

    private XlsxFileReader() {
    }

    static ParsedFile read(byte[] content) {
        try (OPCPackage workbook = OPCPackage.open(new ByteArrayInputStream(content))) {
            return readSheets(workbook).orElseThrow(
                    () -> new FileRejectedException("UNKNOWN_FORMAT", "No sheet header matches any known dataset."));
        } catch (FileRejectedException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new FileRejectedException("UNREADABLE_XLSX", "The file is not a readable XLSX workbook.");
        }
    }

    private static Optional<ParsedFile> readSheets(OPCPackage workbook) throws Exception {
        XSSFReader reader = new XSSFReader(workbook);
        XlsxCellConverter converter = new XlsxCellConverter(reader.getSharedStringsTable(), reader.getStylesTable());
        XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
        while (sheets.hasNext()) {
            try (InputStream sheet = sheets.next()) {
                Optional<ParsedFile> parsed = readSheet(sheets.getSheetName(), sheet, converter);
                if (parsed.isPresent()) {
                    return parsed;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<ParsedFile> readSheet(String name, InputStream sheet, XlsxCellConverter converter)
            throws Exception {
        XlsxSheetCollector collector = new XlsxSheetCollector(name);
        XMLReader parser = XMLHelper.newXMLReader();
        parser.setContentHandler(new XlsxSheetHandler(collector::accept, converter));
        try {
            parser.parse(new InputSource(sheet));
        } catch (XlsxSheetHandler.StopReading stop) {
            return collector.result();
        }
        return collector.result();
    }
}
