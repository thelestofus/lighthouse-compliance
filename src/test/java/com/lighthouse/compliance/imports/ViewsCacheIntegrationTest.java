package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.22S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ViewsCacheIntegrationTest extends AbstractViewsIntegrationTest {

    @BeforeEach
    void importData() throws Exception {
        importDirectory();
    }

    private Set<String> cacheKeys() {
        return redis.keys(CACHE_PREFIX + "*");
    }

    private String teamKey(String managerName) {
        return CACHE_PREFIX + "team:" + baselineRunId() + ":" + personId(managerName);
    }

    @Test
    void teamIsComputedOnTheFirstCallAndServedFromRedisOnTheSecond(CapturedOutput output) throws Exception {
        Json first = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        assertThat(output.getAll()).contains("cache.team").contains("\"outcome\":\"miss\"").doesNotContain("\"outcome\":\"hit\"");
        assertThat(cacheKeys()).containsExactly(teamKey("mgra"));
        assertThat(redis.getExpire(teamKey("mgra"))).isBetween(1L, 600L);

        Json second = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));

        assertThat(output.getAll()).contains("\"outcome\":\"hit\"");
        assertThat(second.size("$.rows")).isEqualTo(first.size("$.rows"));
        assertThat(second.text("$.manager")).isEqualTo(first.text("$.manager"));
    }

    @Test
    void twoManagersGetDifferentCacheEntries() throws Exception {
        Json mgra = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        Json mgrb = json(fetch(TEAM, manager("mgrb")).andExpect(status().isOk()));

        assertThat(cacheKeys()).containsExactlyInAnyOrder(teamKey("mgra"), teamKey("mgrb"));
        assertThat(mgra.size("$.rows")).isEqualTo(2);
        assertThat(mgrb.size("$.rows")).isEqualTo(1);
        assertThat(json(fetch(TEAM, manager("mgra")).andExpect(status().isOk())).size("$.rows")).isEqualTo(2);
    }

    @Test
    void dashboardIsCachedPerNormalizedFilter() throws Exception {
        fetch(DASHBOARD, training()).andExpect(status().isOk());
        fetch(DASHBOARD + "?bu=CACIB", training()).andExpect(status().isOk());

        String run = baselineRunId();
        assertThat(cacheKeys()).containsExactlyInAnyOrder(
                CACHE_PREFIX + "dashboard:" + run + ":bu=|category=|person=",
                CACHE_PREFIX + "dashboard:" + run + ":bu=CACIB|category=|person=");
    }

    @Test
    void aNewCalculationRunChangesTheKeyAndTheNumbers() throws Exception {
        String oldKey = teamKey("mgra");
        Json before = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        assertThat(before.first("$.rows[?(@.name=='BOB Example')].state")).isEqualTo("Non-Compliant");

        completeBobAndRecalculate();

        String newKey = teamKey("mgra");
        Json after = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        assertThat(newKey).isNotEqualTo(oldKey);
        assertThat(after.first("$.rows[?(@.name=='BOB Example')].state")).isEqualTo("Compliant");
        assertThat(after.decimal("$.summary.totalOverdueHours")).isEqualByComparingTo("0");
        assertThat(cacheKeys()).containsExactlyInAnyOrder(oldKey, newKey);
    }
}
