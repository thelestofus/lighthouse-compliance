package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.29S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ViewsPersonKpisIntegrationTest extends AbstractViewsIntegrationTest {

    private static final String JUNE = "&from=2026-06-01&to=2026-06-30";

    @BeforeEach
    void importData() throws Exception {
        importDirectory();
        importAndWait(supplementary("supplementary-more.csv",
                "A3,bob@example.invalid,P,PC1,C1,100,2026-06-15,2026-06-15,1.5,,",
                "A4,tina@example.invalid,P,PC1,C1,50,,2026-03-10,,,"));
    }

    private Json person(String name) throws Exception {
        return json(fetch(DASHBOARD + "?personId=" + personId(name)).andExpect(status().isOk()));
    }

    private String scope(String name) {
        return "$.scopes['person-" + personId(name) + "']";
    }

    private BigDecimal card(Json dashboard, String scope, String key) {
        String value = dashboard.first(scope + ".kpis[?(@.key=='" + key + "')].value");
        return value == null || value.equals("null") ? null : new BigDecimal(value);
    }

    private BigDecimal row(Json dashboard, String scope, String key, String label) {
        return new BigDecimal(dashboard.first(scope + ".kpis[?(@.key=='" + key + "')].rows[?(@.label=='" + label + "')].value"));
    }

    @Test
    void switchingPersonChangesEveryCardAccordingToTheirSourceRecords() throws Exception {
        Json ana = person("ana");
        Json bob = person("bob");
        String anaScope = scope("ana");
        String bobScope = scope("bob");

        assertThat(card(ana, anaScope, "hours")).isEqualByComparingTo("2.5");
        assertThat(card(ana, anaScope, "avg")).isEqualByComparingTo("2.5");
        assertThat(row(ana, anaScope, "avg", "Total hours")).isEqualByComparingTo("2.5");
        assertThat(row(ana, anaScope, "avg", "Active people")).isEqualByComparingTo("1");
        assertThat(card(ana, anaScope, "part")).isEqualByComparingTo("1");
        assertThat(card(ana, anaScope, "dist")).isEqualByComparingTo("1");
        assertThat(card(ana, anaScope, "status")).isEqualByComparingTo("1");
        assertThat(ana.integer(anaScope + ".status.completed")).isEqualTo(1);
        assertThat(ana.integer(anaScope + ".status.inProgress")).isZero();
        assertThat(ana.integer(anaScope + ".status.missingHours")).isZero();
        assertThat(ana.integer(anaScope + ".headline.compliant")).isEqualTo(1);
        assertThat(ana.decimal(anaScope + ".headline.rate")).isEqualByComparingTo("100");
        assertThat(card(ana, anaScope, "comp")).isEqualByComparingTo("100");

        assertThat(card(bob, bobScope, "hours")).isEqualByComparingTo("1.5");
        assertThat(card(bob, bobScope, "avg")).isEqualByComparingTo("1.5");
        assertThat(card(bob, bobScope, "part")).isEqualByComparingTo("1");
        assertThat(bob.integer(bobScope + ".status.completed")).isEqualTo(1);
        assertThat(bob.integer(bobScope + ".headline.compliant")).isEqualTo(1);
    }

    @Test
    void anActivePersonWithoutActivityHasZeroHoursAndCountsAsOnePersonInTheAverage() throws Exception {
        Json cid = person("cid");
        String scope = scope("cid");

        assertThat(card(cid, scope, "hours")).isEqualByComparingTo("0");
        assertThat(card(cid, scope, "avg")).isEqualByComparingTo("0");
        assertThat(row(cid, scope, "avg", "Active people")).isEqualByComparingTo("1");
        assertThat(card(cid, scope, "part")).isEqualByComparingTo("0");
        assertThat(card(cid, scope, "dist")).isEqualByComparingTo("0");
        assertThat(cid.integer(scope + ".status.completed")).isZero();
        assertThat(cid.integer(scope + ".status.inProgress")).isZero();
        assertThat(cid.integer(scope + ".status.notStarted")).isZero();
        assertThat(cid.integer(scope + ".headline.nonCompliant")).isEqualTo(1);
        assertThat(cid.decimal(scope + ".headline.rate")).isEqualByComparingTo("0");
    }

    @Test
    void anActivityWithMissingHoursKeepsTheMissingDataIndication() throws Exception {
        Json tina = person("tina");
        String scope = scope("tina");

        assertThat(card(tina, scope, "hours")).isEqualByComparingTo("0");
        assertThat(row(tina, scope, "hours", "Records with missing hours")).isEqualByComparingTo("1");
        assertThat(tina.integer(scope + ".status.missingHours")).isEqualTo(1);
        assertThat(tina.integer(scope + ".status.inProgress")).isEqualTo(1);
        assertThat(card(tina, scope, "part")).isEqualByComparingTo("1");
    }

    @Test
    void aRateWithAZeroDenominatorIsNotAvailable() throws Exception {
        Json ana = person("ana");
        String scope = scope("ana");

        assertThat(card(ana, scope, "rate")).isNull();
        assertThat(row(ana, scope, "rate", "Numerator")).isEqualByComparingTo("0");
        assertThat(row(ana, scope, "rate", "Denominator")).isEqualByComparingTo("0");
        assertThat(card(ana, scope, "req")).isEqualByComparingTo("0");
    }

    @Test
    void aCompletionBeforeTheReportingIntervalStillSatisfiesTheObligation() throws Exception {
        Json ana = json(fetch(DASHBOARD + "?personId=" + personId("ana") + JUNE).andExpect(status().isOk()));
        String scope = scope("ana");

        assertThat(card(ana, scope, "hours")).isEqualByComparingTo("0");
        assertThat(row(ana, scope, "avg", "Active people")).isEqualByComparingTo("1");
        assertThat(ana.integer(scope + ".headline.compliant")).isEqualTo(1);
        assertThat(ana.integer(scope + ".headline.nonCompliant")).isZero();
        assertThat(ana.integer(scope + ".headline.obligations.count")).isEqualTo(1);
        assertThat(ana.integer(scope + ".headline.obligations.total")).isEqualTo(1);
    }

    @Test
    void companyBuCategoryAndTeamViewsAreUnchangedByThePersonFilter() throws Exception {
        Json plain = json(fetch(DASHBOARD + "?category=KLx_Int").andExpect(status().isOk()));
        Json withPerson = person("ana");

        for (String scope : new String[] {"$.scopes.all", "$.scopes.cacib"}) {
            assertThat(card(withPerson, scope, "hours")).isEqualByComparingTo("4");
            assertThat(card(withPerson, scope, "avg")).isEqualByComparingTo("0.6666666667");
            assertThat(card(withPerson, scope, "part")).isEqualByComparingTo("3");
            assertThat(card(withPerson, scope, "dist")).isEqualByComparingTo("1");
            assertThat(row(withPerson, scope, "avg", "Active people")).isEqualByComparingTo("6");
            assertThat(withPerson.integer(scope + ".status.missingHours")).isEqualTo(1);
        }
        assertThat(card(plain, "$.scopes['category-klx-int']", "hours")).isEqualByComparingTo("4");
        assertThat(card(plain, "$.scopes['category-klx-int']", "avg")).isEqualByComparingTo("0.6666666667");
        assertThat(card(plain, "$.scopes['category-klx-int']", "part")).isEqualByComparingTo("3");
        Json team = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));
        assertThat(team.size("$.rows")).isEqualTo(2);
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].state")).isEqualTo("Compliant");
    }

    @Test
    void unknownPersonIsNotFound() throws Exception {
        fetch(DASHBOARD + "?personId=" + unknownId()).andExpect(status().isNotFound());
        fetch(KPIS + "/hours/trace?personId=" + unknownId()).andExpect(status().isNotFound());
        fetch(DASHBOARD + "?personId=" + personId("ana"), employee("ana")).andExpect(status().isForbidden());
    }

    @Test
    void traceOfAPersonMatchesTheCard() throws Exception {
        String tinaId = personId("tina");
        Json hours = json(fetch(KPIS + "/hours/trace?personId=" + tinaId).andExpect(status().isOk()));
        Json anaHours = json(fetch(KPIS + "/hours/trace?personId=" + personId("ana")).andExpect(status().isOk()));
        Json compliance = json(fetch(KPIS + "/COMPLIANCE_RATE/trace?personId=" + tinaId).andExpect(status().isOk()));
        Json employee = json(fetch(KPIS + "/comp/trace?personId=" + personId("bob")).andExpect(status().isOk()));

        assertThat(hours.text("$.scopeType")).isEqualTo("PERSON");
        assertThat(hours.text("$.scopeKey")).isEqualTo(tinaId);
        assertThat(hours.decimal("$.value")).isEqualByComparingTo("0");
        assertThat(hours.integer("$.records.totalItems")).isEqualTo(1);
        assertThat(hours.isNull("$.records.items[0].hours")).isTrue();
        assertThat(anaHours.decimal("$.value")).isEqualByComparingTo("2.5");
        assertThat(anaHours.integer("$.records.totalItems")).isEqualTo(1);
        assertThat(anaHours.decimal("$.records.items[0].hours")).isEqualByComparingTo("2.5");
        assertThat(compliance.integer("$.numerator")).isZero();
        assertThat(compliance.integer("$.denominator")).isEqualTo(1);
        assertThat(compliance.integer("$.records.totalItems")).isEqualTo(1);
        assertThat(employee.integer("$.numerator")).isEqualTo(1);
        assertThat(employee.integer("$.denominator")).isEqualTo(1);
        assertThat(employee.integer("$.records.totalItems")).isEqualTo(1);
        fetch(KPIS + "/hours/trace?scopeType=PERSON&scopeKey=x").andExpect(status().isBadRequest());
    }
}
