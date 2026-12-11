package com.lighthouse.compliance.imports.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MultipartUploadsTest {

    @Test
    void stripsPathsAndControlCharacters() {
        assertThat(MultipartUploads.sanitizeName("C:\\temp\\dir/ab\u0007c.csv")).isEqualTo("abc.csv");
    }

    @Test
    void stripsUnicodeFormatAndBidiControlCharacters() {
        assertThat(MultipartUploads.sanitizeName("report\u202Egnp.csv\u200B\u2066")).isEqualTo("reportgnp.csv");
    }

    @Test
    void fallsBackWhenNothingIsLeft() {
        assertThat(MultipartUploads.sanitizeName("\u202E\u200B")).isEqualTo("unnamed");
        assertThat(MultipartUploads.sanitizeName(null)).isEqualTo("unnamed");
    }
}
