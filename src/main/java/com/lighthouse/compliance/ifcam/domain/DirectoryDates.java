package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.IsoDate;
import java.time.format.DateTimeFormatter;

final class DirectoryDates {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DirectoryDates() {
    }

    static String format(String hrValue) {
        return IsoDate.parse(hrValue).map(FORMAT::format).orElse("");
    }
}
