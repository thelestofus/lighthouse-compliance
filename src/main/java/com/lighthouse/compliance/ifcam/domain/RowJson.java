package com.lighthouse.compliance.ifcam.domain;

import tools.jackson.databind.json.JsonMapper;

final class RowJson {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private RowJson() {
    }

    static String of(DirectoryRow row) {
        return MAPPER.writeValueAsString(row.values());
    }
}
