package com.lighthouse.compliance.imports.domain;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

public record SourceRecordData(String naturalKey, Map<String, String> values) {

    public String contentHash() {
        return Sha256.hex(new TreeMap<>(values).toString().getBytes(StandardCharsets.UTF_8));
    }
}
