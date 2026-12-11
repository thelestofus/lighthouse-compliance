package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Fixtures;
import com.lighthouse.compliance.support.Json;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

@TestPropertySource(properties = {
        "lighthouse.imports.scheduler.enabled=false",
        "lighthouse.imports.max-files-per-batch=2"
})
class ImportRequestValidationIntegrationTest extends AbstractImportIntegrationTest {

    private static final String ACTIVITIES = "/api/compliance/activities";

    private void assertInvalidParameter(String path, String field) throws Exception {
        ResultActions result = fetch(path)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        Json problem = json(result);
        assertThat(problem.integer("$.status")).isEqualTo(400);
        assertThat(problem.size("$.errors")).isEqualTo(1);
        assertThat(problem.text("$.errors[0].field")).isEqualTo(field);
        assertThat(problem.text("$.errors[0].reason")).isNotBlank();
        assertThat(problem.text("$.correlationId")).isNotBlank();
    }

    @Test
    void batchPageSizeBelowOneIsBadRequest() throws Exception {
        assertInvalidParameter(IMPORTS + "?size=0", "size");
    }

    @Test
    void batchPageSizeAboveFiftyIsBadRequest() throws Exception {
        assertInvalidParameter(IMPORTS + "?size=51", "size");
    }

    @Test
    void negativePageIsBadRequest() throws Exception {
        assertInvalidParameter(IMPORTS + "?page=-1", "page");
    }

    @Test
    void diagnosticsPageSizeAboveTwoHundredIsBadRequest() throws Exception {
        assertInvalidParameter(IMPORTS + "/" + UUID.randomUUID() + "/diagnostics?size=201", "size");
    }

    @Test
    void activityPageSizeAboveOneHundredIsBadRequest() throws Exception {
        assertInvalidParameter(ACTIVITIES + "?size=101", "size");
    }

    @Test
    void unknownProviderIsBadRequest() throws Exception {
        assertInvalidParameter(ACTIVITIES + "?provider=FOO", "provider");
    }

    @Test
    void unknownSeverityIsBadRequest() throws Exception {
        assertInvalidParameter(IMPORTS + "/" + UUID.randomUUID() + "/diagnostics?severity=LOUD", "severity");
    }

    @Test
    void moreFilesThanTheBatchLimitIsBadRequestAndStoresNothing() throws Exception {
        upload(training(), fixture(Fixtures.IFCAM_FILE), fixture(Fixtures.LINKEDIN_FILE), fixture(Fixtures.PLURALSIGHT_FILE))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        assertNothingStored();
    }

    @Test
    void tokenWithoutPreferredUsernameUsesTheSubject() throws Exception {
        var subjectOnly = jwt().jwt(token -> token.subject("subject-only-1")).authorities(new SimpleGrantedAuthority("ROLE_TRAINING"));

        ResultActions accepted = upload(subjectOnly, csv(Fixtures.PLURALSIGHT_FILE, smallPluralsight()))
                .andExpect(status().isAccepted());

        assertThat(json(accepted).text("$.requestedBy")).isEqualTo("subject-only-1");
    }
}
