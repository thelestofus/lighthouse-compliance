package com.lighthouse.compliance.imports.service;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
final class RowHeartbeat {

    static final int ROWS_PER_BEAT = 500;

    private final Runnable beat;
    private int rows;

    void rowProcessed() {
        rows++;
        if (rows % ROWS_PER_BEAT == 0) {
            beat.run();
        }
    }
}
