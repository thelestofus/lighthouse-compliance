package com.lighthouse.compliance.platform.logging;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ReadLog {

    private ReadLog() {
    }

    public static void success(String operation, int count) {
        log.atDebug()
                .addKeyValue("operation", operation)
                .addKeyValue("outcome", "success")
                .addKeyValue("count", count)
                .log("read.completed");
    }
}
