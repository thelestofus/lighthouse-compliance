package com.lighthouse.compliance.imports;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.calculation.service.CalculationRunExecutor;
import com.lighthouse.compliance.calculation.service.CalculationService;
import java.sql.Connection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@TestPropertySource(properties = {
        "lighthouse.calculation.max-running-recalculations=1",
        "lighthouse.imports.poll-interval=PT0.25S"
})
class RecalculationLimitIntegrationTest extends AbstractImportIntegrationTest {

    private static final String SCENARIOS = "/api/compliance/scenarios";
    private static final String BASELINE = SCENARIOS + "/00000000-0000-0000-0000-000000000001";
    private static final String PARAMETERS = "{\"referenceDate\":\"2026-01-01\",\"reportingStart\":\"2026-01-01\","
            + "\"reportingEnd\":\"2026-12-10\",\"shortCourseMaxHours\":20,\"trainingWarningDaysShort\":15,"
            + "\"trainingWarningDaysLong\":30,\"certificationWarningDays\":60,\"roleRegexMode\":\"CONTAINS\",\"currency\":\"EUR\"}";

    @MockitoSpyBean
    CalculationRunExecutor executor;

    @Autowired
    CalculationService calculations;

    @Autowired
    DataSource dataSource;

    private int runs() {
        return jdbc.queryForObject("SELECT count(*) FROM compliance.calculation_run WHERE status = 'COMPLETED'", Integer.class);
    }

    @Test
    void refusesAUserRecalculationWhileTheLimitIsTakenAndStillRunsTheSystemRecalculation() throws Exception {
        importAndWait(SyntheticFiles.hr(), SyntheticFiles.structures(), SyntheticFiles.groups(), SyntheticFiles.mapping(),
                SyntheticFiles.catalogue(), SyntheticFiles.supplementary());
        int before = runs();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean first = new AtomicBoolean(true);
        doAnswer(invocation -> {
            if (first.getAndSet(false)) {
                entered.countDown();
                assertThat(release.await(30, SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(executor).execute(any(), any());
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> held = pool.submit(() -> mockMvc.perform(post(BASELINE + "/recalculate").with(training()))
                    .andReturn().getResponse().getStatus());
            assertThat(entered.await(30, SECONDS)).isTrue();

            mockMvc.perform(post(BASELINE + "/recalculate").with(training()))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(header().string("Retry-After", "10"));
            calculations.recalculateBaselineAfterImport();
            assertThat(runs()).isEqualTo(before + 1);

            release.countDown();
            assertThat(held.get(30, SECONDS)).isEqualTo(200);
            assertThat(runs()).isEqualTo(before + 2);
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void refusesAParameterChangeWhileTheScenarioIsLockedInsteadOfWaiting() throws Exception {
        String simulation = json(mockMvc.perform(post(SCENARIOS).with(training())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Busy\"}"))
                .andExpect(status().isCreated())).text("$.id");
        String path = SCENARIOS + "/" + simulation;

        try (Connection holder = dataSource.getConnection()) {
            holder.setAutoCommit(false);
            holder.createStatement().execute("SELECT id FROM compliance.scenario WHERE id = '" + simulation + "' FOR UPDATE");

            mockMvc.perform(put(path + "/parameters").with(training()).contentType(MediaType.APPLICATION_JSON).content(PARAMETERS))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(header().string("Retry-After", "10"));
            mockMvc.perform(post(path + "/reset").with(training())).andExpect(status().isTooManyRequests());
            holder.rollback();
        }

        mockMvc.perform(put(path + "/parameters").with(training()).contentType(MediaType.APPLICATION_JSON).content(PARAMETERS))
                .andExpect(status().isOk());
    }
}
