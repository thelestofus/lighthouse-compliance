package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.scheduler.enabled=false",
        "lighthouse.imports.max-batches-per-user=10",
        "lighthouse.imports.max-pending-batches=2"
})
class ImportPendingLimitIntegrationTest extends AbstractImportIntegrationTest {

    @Test
    void thirdPendingBatchIsTooManyRequestsForAnyUser() throws Exception {
        upload(asUser("training-1", "pedro.almeida.training", "ROLE_TRAINING"),
                csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight())).andExpect(status().isAccepted());
        upload(asUser("training-1", "pedro.almeida.training", "ROLE_TRAINING"),
                csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight())).andExpect(status().isAccepted());

        upload(asUser("training-2", "paula.souza.training", "ROLE_TRAINING"),
                csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight()))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "30"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        assertThat(count("import_batch")).isEqualTo(2);
    }
}
