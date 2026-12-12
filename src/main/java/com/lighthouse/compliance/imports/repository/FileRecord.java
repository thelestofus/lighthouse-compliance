package com.lighthouse.compliance.imports.repository;

import java.util.Map;

public interface FileRecord {

    String getNaturalKey();

    int getRowNumber();

    Map<String, String> getValues();
}
