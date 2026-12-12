package com.lighthouse.compliance.acceptance.domain;

import java.util.List;
import java.util.stream.IntStream;

public final class AcceptanceCases {

    public static final String ID_PATTERN = "AT(0[1-9]|1[0-7])";
    public static final String RESULT_PATTERN = "PASSED|FAILED|NOT_EXECUTED";
    public static final int TOTAL = 17;
    public static final List<String> IDS = IntStream.rangeClosed(1, TOTAL).mapToObj(number -> String.format("AT%02d", number)).toList();

    private AcceptanceCases() {
    }
}
