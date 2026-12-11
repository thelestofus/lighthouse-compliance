package com.lighthouse.compliance.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

public final class Fixtures {

    public static final String IFCAM_FILE = "20261118_Extract_IFCAM_synthetic.csv";
    public static final String LINKEDIN_FILE = "LinkedIn_LearnerDetail_30Sep2026-31Oct2026.csv";
    public static final String PLURALSIGHT_FILE = "Pluralsight_CourseSummary_202610.csv";

    private Fixtures() {
    }

    public static byte[] bytes(String name) {
        try (InputStream stream = Fixtures.class.getResourceAsStream("/fixtures/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing fixture " + name);
            }
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
