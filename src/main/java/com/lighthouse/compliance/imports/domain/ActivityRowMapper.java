package com.lighthouse.compliance.imports.domain;

public interface ActivityRowMapper {

    ActivityProvider provider();

    MappedRow map(CsvRow row, FileContext context);
}
