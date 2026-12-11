package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.23S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ViewsRedisOutageIntegrationTest extends AbstractViewsIntegrationTest {

    @Test
    void viewsStillAnswerWhenRedisIsStopped(CapturedOutput output) throws Exception {
        importDirectory();
        REDIS.stop();

        Json team = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        Json dashboard = json(fetch(DASHBOARD, training()).andExpect(status().isOk()));

        assertThat(team.size("$.rows")).isEqualTo(2);
        assertThat(dashboard.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(output.getAll()).contains("\"dependency\":\"redis\"").contains("\"outcome\":\"error\"");
    }
}
