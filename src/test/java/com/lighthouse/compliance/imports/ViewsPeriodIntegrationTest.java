package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.28S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ViewsPeriodIntegrationTest extends AbstractViewsIntegrationTest {

    private static final String JANUARY = "?from=2026-01-01&to=2026-01-31";
    private static final String JUNE = "?from=2026-06-01&to=2026-06-30";
    private static final String AUGUST = "?from=2026-08-01&to=2026-08-31";

    @BeforeEach
    void importData() throws Exception {
        importDirectory();
        importAndWait(supplementary("supplementary-june.csv", "A3,bob@example.invalid,P,PC1,C1,100,2026-06-15,2026-06-15,1.5,,"));
    }

    private String hours(Json dashboard) {
        return dashboard.first("$.scopes.all.kpis[?(@.key=='hours')].value");
    }

    private String participations(Json dashboard) {
        return dashboard.first("$.scopes.all.kpis[?(@.key=='part')].value");
    }

    @Test
    void withoutAPeriodTheAppliedIntervalIsTheRunInterval() throws Exception {
        Json dashboard = json(fetch(DASHBOARD).andExpect(status().isOk()));

        assertThat(dashboard.text("$.interval.from")).isEqualTo("2026-01-01");
        assertThat(dashboard.text("$.interval.to")).isEqualTo("2026-12-10");
        assertThat(dashboard.text("$.reportingInterval.from")).isEqualTo("2026-01-01");
        assertThat(dashboard.text("$.reportingInterval.to")).isEqualTo("2026-12-10");
        assertThat(hours(dashboard)).isEqualTo("4.0");
        assertThat(participations(dashboard)).isEqualTo("2.0");
    }

    @Test
    void aPeriodWithoutActivitiesZeroesTheActivityKpisAndKeepsTheHeadline() throws Exception {
        Json full = json(fetch(DASHBOARD).andExpect(status().isOk()));
        Json empty = json(fetch(DASHBOARD + AUGUST).andExpect(status().isOk()));

        assertThat(empty.text("$.interval.from")).isEqualTo("2026-08-01");
        assertThat(empty.text("$.interval.to")).isEqualTo("2026-08-31");
        assertThat(empty.text("$.reportingInterval.from")).isEqualTo("2026-01-01");
        assertThat(empty.text("$.reportingInterval.to")).isEqualTo("2026-12-10");
        assertThat(hours(empty)).isEqualTo("0");
        assertThat(participations(empty)).isEqualTo("0");
        assertThat(empty.integer("$.scopes.all.headline.compliant")).isEqualTo(full.integer("$.scopes.all.headline.compliant"));
        assertThat(empty.integer("$.scopes.all.headline.nonCompliant")).isEqualTo(full.integer("$.scopes.all.headline.nonCompliant"));
        assertThat(empty.decimal("$.scopes.all.headline.rate")).isEqualByComparingTo(full.decimal("$.scopes.all.headline.rate"));
        assertThat(empty.decimal("$.scopes.all.headline.hoursToClear")).isEqualByComparingTo(full.decimal("$.scopes.all.headline.hoursToClear"));
    }

    @Test
    void aPeriodCoveringASubsetOfTheActivitiesMatchesThatSubset() throws Exception {
        Json january = json(fetch(DASHBOARD + JANUARY).andExpect(status().isOk()));
        Json june = json(fetch(DASHBOARD + JUNE + "&bu=CACIB").andExpect(status().isOk()));

        assertThat(hours(january)).isEqualTo("2.5");
        assertThat(participations(january)).isEqualTo("1");
        assertThat(june.first("$.scopes.cacib.kpis[?(@.key=='hours')].value")).isEqualTo("1.5");
        assertThat(june.first("$.scopes.cacib.kpis[?(@.key=='part')].value")).isEqualTo("1");
        assertThat(hours(june)).isEqualTo("1.5");
    }

    @Test
    void invalidPeriodsAreRejected() throws Exception {
        fetch(DASHBOARD + "?from=2026-01-01").andExpect(status().isBadRequest());
        fetch(DASHBOARD + "?to=2026-01-31").andExpect(status().isBadRequest());
        fetch(DASHBOARD + "?from=2026-02-01&to=2026-01-31").andExpect(status().isBadRequest());
        fetch(DASHBOARD + "?from=2026-12-01&to=2026-12-11").andExpect(status().isBadRequest());
        fetch(DASHBOARD + "?from=2021-01-01&to=2026-01-01").andExpect(status().isBadRequest());
        fetch(DASHBOARD + "?from=2026-01-01&to=2026-01-31").andExpect(status().isOk());
        fetch(DASHBOARD + "?from=2021-12-11&to=2026-12-10").andExpect(status().isOk());
        fetch(KPIS + "/hours/trace?from=2026-01-01").andExpect(status().isBadRequest());
        fetch(KPIS + "/hours/trace?from=2026-02-01&to=2026-01-31").andExpect(status().isBadRequest());
        fetch(KPIS + "/hours/trace?from=2026-12-01&to=2026-12-11").andExpect(status().isBadRequest());
        fetch(KPIS + "/hours/trace?from=2021-01-01&to=2026-01-01").andExpect(status().isBadRequest());
    }

    @Test
    void activityTraceListsOnlyTheRecordsInsideThePeriod() throws Exception {
        Json all = json(fetch(KPIS + "/hours/trace").andExpect(status().isOk()));
        Json june = json(fetch(KPIS + "/hours/trace" + JUNE).andExpect(status().isOk()));
        Json empty = json(fetch(KPIS + "/hours/trace" + AUGUST).andExpect(status().isOk()));

        assertThat(all.integer("$.records.totalItems")).isEqualTo(2);
        assertThat(all.decimal("$.value")).isEqualByComparingTo("4");
        assertThat(june.integer("$.records.totalItems")).isEqualTo(1);
        assertThat(june.text("$.records.items[0].date")).isEqualTo("2026-06-15");
        assertThat(june.decimal("$.value")).isEqualByComparingTo("1.5");
        assertThat(empty.integer("$.records.totalItems")).isZero();
        assertThat(empty.decimal("$.value")).isEqualByComparingTo("0");
    }

    @Test
    void rateKpiTraceIgnoresThePeriod() throws Exception {
        Json all = json(fetch(KPIS + "/EMPLOYEE_RATE/trace").andExpect(status().isOk()));
        Json august = json(fetch(KPIS + "/EMPLOYEE_RATE/trace" + AUGUST).andExpect(status().isOk()));

        assertThat(august.integer("$.numerator")).isEqualTo(all.integer("$.numerator"));
        assertThat(august.integer("$.denominator")).isEqualTo(all.integer("$.denominator"));
        assertThat(august.integer("$.records.totalItems")).isEqualTo(all.integer("$.records.totalItems"));
    }

    @Test
    void aRepeatedPeriodRequestIsServedFromTheCacheWithoutRecalculating(CapturedOutput output) throws Exception {
        Json first = json(fetch(DASHBOARD + JUNE).andExpect(status().isOk()));
        Json second = json(fetch(DASHBOARD + JUNE).andExpect(status().isOk()));

        assertThat(hours(second)).isEqualTo(hours(first));
        assertThat(output.getAll()).containsOnlyOnce("\"operation\":\"kpi.period\"");
        fetch(DASHBOARD + JANUARY).andExpect(status().isOk());
        assertThat(redis.keys(CACHE_PREFIX + "dashboard:" + baselineRunId() + ":*")).containsExactlyInAnyOrder(
                CACHE_PREFIX + "dashboard:" + baselineRunId() + ":bu=|category=|person=|period=2026-06-01..2026-06-30",
                CACHE_PREFIX + "dashboard:" + baselineRunId() + ":bu=|category=|person=|period=2026-01-01..2026-01-31");
    }
}
