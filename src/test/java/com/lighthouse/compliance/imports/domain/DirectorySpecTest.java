package com.lighthouse.compliance.imports.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.DatasetHeaders;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class DirectorySpecTest {

    private static List<String> expected() {
        return new ArrayList<>(DatasetHeaders.columns(DatasetHeaders.DIRECTORY_SPEC).stream().map(String::valueOf).toList());
    }

    @Test
    void matchingHeaderIsVerified() {
        RowDiagnostic diagnostic = DirectorySpec.verify(expected());

        assertThat(diagnostic.severity()).isEqualTo(Severity.INFO);
        assertThat(diagnostic.code()).isEqualTo("DIRECTORY_SPEC_VERIFIED");
        assertThat(diagnostic.rowNumber()).isNull();
    }

    @Test
    void missingAndUnexpectedColumnsAreListed() {
        List<String> header = expected();
        header.remove("Login");
        header.add("Extra");

        RowDiagnostic diagnostic = DirectorySpec.verify(header);

        assertThat(diagnostic.severity()).isEqualTo(Severity.ERROR);
        assertThat(diagnostic.code()).isEqualTo("DIRECTORY_SPEC_MISMATCH");
        assertThat(diagnostic.detail()).isEqualTo("Missing columns: Login; Unexpected columns: Extra");
    }

    @Test
    void differentOrderIsAMismatch() {
        List<String> header = expected();
        Collections.swap(header, 0, 1);

        RowDiagnostic diagnostic = DirectorySpec.verify(header);

        assertThat(diagnostic.code()).isEqualTo("DIRECTORY_SPEC_MISMATCH");
        assertThat(diagnostic.detail()).isEqualTo("The columns are not in the expected order.");
    }
}
