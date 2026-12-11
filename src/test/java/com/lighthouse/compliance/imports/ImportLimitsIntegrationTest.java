package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Fixtures;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.scheduler.enabled=false",
        "lighthouse.imports.max-batches-per-user=2",
        "lighthouse.imports.max-pending-batches=10",
        "lighthouse.imports.max-file-size=1KB"
})
class ImportLimitsIntegrationTest extends AbstractImportIntegrationTest {

    @Test
    void thirdBatchOfTheSameUserIsTooManyRequests() throws Exception {
        upload(training(), csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight())).andExpect(status().isAccepted());
        upload(training(), csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight())).andExpect(status().isAccepted());

        String retryAfter = upload(training(), csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight()))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andReturn().getResponse().getHeader("Retry-After");

        assertThat(retryAfter).matches("\\d+");
        assertThat(Long.parseLong(retryAfter)).isGreaterThanOrEqualTo(1);
        assertThat(count("import_batch")).isEqualTo(2);
        assertThat(count("import_file")).isEqualTo(2);
    }

    @Test
    void fileAboveTheSizeLimitIsPayloadTooLarge() throws Exception {
        byte[] content = new byte[2048];
        Arrays.fill(content, (byte) 'a');

        upload(training(), csv(Fixtures.PLURALSIGHT_FILE, content))
                .andExpect(status().is(413))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        assertNothingStored();
    }
}
