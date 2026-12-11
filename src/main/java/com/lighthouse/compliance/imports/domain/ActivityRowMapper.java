package com.lighthouse.compliance.imports.domain;

public interface ActivityRowMapper {

    MappedRow map(CsvRow row, FileContext context);
}
