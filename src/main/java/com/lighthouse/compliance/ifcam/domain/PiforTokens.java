package com.lighthouse.compliance.ifcam.domain;

import java.util.Arrays;
import java.util.List;

final class PiforTokens {

    private static final String SEPARATOR = "|";

    private PiforTokens() {
    }

    static String join(List<String> codes) {
        return String.join(SEPARATOR, codes);
    }

    static String normalize(String value) {
        return join(Arrays.stream(value.split("\\|")).map(String::strip).filter(token -> !token.isEmpty()).distinct().sorted()
                .toList());
    }
}
