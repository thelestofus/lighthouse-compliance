package com.lighthouse.compliance.imports.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RowHeartbeatTest {

    @Test
    void beatsEveryFiveHundredRows() {
        AtomicInteger beats = new AtomicInteger();
        RowHeartbeat heartbeat = new RowHeartbeat(beats::incrementAndGet);

        for (int row = 1; row <= 1499; row++) {
            heartbeat.rowProcessed();
        }

        assertThat(beats).hasValue(2);
        heartbeat.rowProcessed();
        assertThat(beats).hasValue(3);
    }
}
