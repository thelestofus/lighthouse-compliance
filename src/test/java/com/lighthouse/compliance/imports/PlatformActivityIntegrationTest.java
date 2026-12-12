package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.27S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class PlatformActivityIntegrationTest extends AbstractViewsIntegrationTest {

    private static final String PLATFORM_ACTIVITY = ME + "/platform-activity";

    @BeforeEach
    void importData() throws Exception {
        importDirectory();
        completeBobAndRecalculate();
    }

    @Test
    void returnsOnlyTheCallerMatchedRowsGroupedByProvider() throws Exception {
        importAndWait(csv("pluralsight.csv", smallPluralsight()));
        recalculate();

        Json ana = json(fetch(PLATFORM_ACTIVITY, employee("ana")).andExpect(status().isOk()));
        Json bob = json(fetch(PLATFORM_ACTIVITY, employee("bob")).andExpect(status().isOk()));

        assertThat(ana.size("$")).isEqualTo(2);
        assertThat(ana.texts("$[*].provider")).containsExactly("PLURALSIGHT", "SUPPLEMENTARY");
        assertThat(ana.integer("$[0].records")).isEqualTo(1);
        assertThat(ana.decimal("$[0].hours")).isEqualByComparingTo("1.5");
        assertThat(ana.text("$[0].lastActivityOn")).isEqualTo("2026-10-10");
        assertThat(ana.integer("$[1].records")).isEqualTo(1);
        assertThat(ana.decimal("$[1].hours")).isEqualByComparingTo("2.5");
        assertThat(ana.text("$[1].lastActivityOn")).isEqualTo("2026-01-18");
        assertThat(bob.size("$")).isEqualTo(1);
        assertThat(bob.text("$[0].provider")).isEqualTo("SUPPLEMENTARY");
        assertThat(bob.integer("$[0].records")).isEqualTo(1);
    }

    @Test
    void personWithoutActivityGetsAnEmptyList() throws Exception {
        String body = fetch(PLATFORM_ACTIVITY, employee("cid")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(body).isEqualTo("[]");
    }

    @Test
    void isAvailableToEmployeeManagerAndTrainingOnly() throws Exception {
        fetch(PLATFORM_ACTIVITY, manager("mgra")).andExpect(status().isOk());
        fetch(PLATFORM_ACTIVITY, asUser("sub-tina", "tina", "ROLE_TRAINING")).andExpect(status().isOk());
        fetch(PLATFORM_ACTIVITY, finance()).andExpect(status().isForbidden());
        fetch(PLATFORM_ACTIVITY, employee("stranger")).andExpect(status().isNotFound());
    }
}
