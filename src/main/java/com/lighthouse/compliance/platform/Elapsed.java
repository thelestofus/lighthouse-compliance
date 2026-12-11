package com.lighthouse.compliance.platform;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public final class Elapsed {

    private Elapsed() {
    }

    public static long millis(Clock clock, Instant started) {
        return Duration.between(started, clock.instant()).toMillis();
    }
}
