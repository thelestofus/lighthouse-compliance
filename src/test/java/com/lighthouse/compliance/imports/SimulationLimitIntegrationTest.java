package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

@TestPropertySource(properties = "lighthouse.calculation.max-simulations=2")
class SimulationLimitIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SCENARIOS = "/api/compliance/scenarios";

    private ResultActions create(String name) throws Exception {
        return mockMvc.perform(post(SCENARIOS).with(training())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"));
    }

    private String createdId(String name) throws Exception {
        return json(create(name).andExpect(status().isCreated())).text("$.id");
    }

    @Test
    void refusesASimulationAboveTheLimitWithoutSavingIt() throws Exception {
        createdId("First");
        createdId("Second");

        create("Third").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("At most 2 simulations can exist. Delete one first."));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM compliance.scenario WHERE kind = 'SIMULATION'", Integer.class))
                .isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compliance.audit_event WHERE action = 'SCENARIO_CREATED'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void acceptsANewSimulationAfterOneIsDeleted() throws Exception {
        String first = createdId("First");
        createdId("Second");
        mockMvc.perform(delete(SCENARIOS + "/" + first).with(training())).andExpect(status().isNoContent());

        create("Third").andExpect(status().isCreated());
    }

    @RepeatedTest(10)
    void concurrentCreationsDoNotExceedTheLimit() throws Exception {
        createdId("First");
        int attempts = 6;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        try {
            List<Future<Integer>> statuses = new ArrayList<>();
            for (int attempt = 0; attempt < attempts; attempt++) {
                String name = "Parallel " + attempt;
                statuses.add(pool.submit(() -> {
                    start.await();
                    return create(name).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> status : statuses) {
                results.add(status.get(30, TimeUnit.SECONDS));
            }

            assertThat(results).containsOnlyOnce(201);
            assertThat(results).filteredOn(code -> code == 409).hasSize(attempts - 1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM compliance.scenario WHERE kind = 'SIMULATION'", Integer.class))
                    .isEqualTo(2);
        } finally {
            pool.shutdownNow();
        }
    }
}
