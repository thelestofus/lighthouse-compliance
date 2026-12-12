package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.Json;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.21S",
        "lighthouse.imports.max-batches-per-user=1000"
})
class ViewsApiIntegrationTest extends AbstractViewsIntegrationTest {

    private static final List<String> TRAINING_ONLY = List.of(DASHBOARD, PEOPLE, KPIS + "/COMPLIANCE_RATE/trace", AUDIT);

    @BeforeEach
    void importData() throws Exception {
        importDirectory();
    }

    @Test
    void homeShowsTheCallerOwnDeadlineAndCourses() throws Exception {
        Json home = json(fetch(ME + "/home", employee("bob")).andExpect(status().isOk()));

        assertThat(home.text("$.referenceDate")).isEqualTo("2026-12-10");
        assertThat(home.text("$.status")).isEqualTo("Non-Compliant");
        assertThat(home.integer("$.overdueCount")).isEqualTo(1);
        assertThat(home.size("$.start")).isEqualTo(1);
        assertThat(home.text("$.start[0].courseId")).isEqualTo("C1");
        assertThat(home.text("$.start[0].title")).isEqualTo("Ethics basics");
        assertThat(home.decimal("$.start[0].durationHours")).isEqualByComparingTo("2");
        assertThat(home.text("$.next[0].state")).isEqualTo("Non-Compliant");
        assertThat(home.text("$.next[0].trainingStatus")).isEqualTo("Not Completed");
        assertThat(home.bool("$.next[0].overdue")).isTrue();
        assertThat(home.text("$.deadline.entryDate")).isEqualTo("2026-01-05");
        assertThat(home.text("$.deadline.due")).isEqualTo("2026-02-04");
        assertThat(home.integer("$.deadline.initialDays")).isEqualTo(30);
        assertThat(home.integer("$.deadline.hrRow")).isEqualTo(hrRowOf("bob"));
        assertThat(home.text("$.deadline.mappingFile")).isEqualTo("mapping.csv");
        assertThat(home.text("$.catalogueFile")).isEqualTo("catalogue.csv");
    }

    @Test
    void homeOfAPersonWithCompletedTrainingHasNothingToStart() throws Exception {
        Json home = json(fetch(ME + "/home", employee("ana")).andExpect(status().isOk()));

        assertThat(home.text("$.status")).isEqualTo("Compliant");
        assertThat(home.integer("$.overdueCount")).isZero();
        assertThat(home.size("$.start")).isZero();
        assertThat(home.size("$.next")).isZero();
    }

    @Test
    void homeIsAvailableToEmployeeManagerAndTraining() throws Exception {
        fetch(ME + "/home", employee("ana")).andExpect(status().isOk());
        fetch(ME + "/home", manager("mgra")).andExpect(status().isOk());
        fetch(ME + "/home", asUser("sub-tina", "tina", "ROLE_TRAINING")).andExpect(status().isOk());
    }

    @Test
    void callerWithoutAPersonRecordGetsNotFound() throws Exception {
        fetch(ME + "/home", employee("stranger")).andExpect(status().isNotFound());
        fetch(ME + "/obligations", employee("stranger")).andExpect(status().isNotFound());
    }

    @Test
    void obligationsSplitCompletedFromToDoWithEvidence() throws Exception {
        Json ana = json(fetch(ME + "/obligations", employee("ana")).andExpect(status().isOk()));
        Json bob = json(fetch(ME + "/obligations", employee("bob")).andExpect(status().isOk()));

        assertThat(ana.text("$.context.person")).isEqualTo("ANA Example");
        assertThat(ana.text("$.context.manager")).isEqualTo("MGRA Example");
        assertThat(ana.integer("$.summary.completed")).isEqualTo(1);
        assertThat(ana.integer("$.summary.total")).isEqualTo(1);
        assertThat(ana.integer("$.summary.overdue")).isZero();
        assertThat(ana.size("$.todo")).isZero();
        assertThat(ana.text("$.completed[0].id")).isEqualTo("C1");
        assertThat(ana.text("$.completed[0].completedOn")).isEqualTo("2026-01-20");
        assertThat(ana.text("$.completed[0].state")).isEqualTo("Completed");
        assertThat(ana.text("$.evidence[0].activity[0].fileName")).isEqualTo("supplementary.csv");
        assertThat(ana.integer("$.evidence[0].activity[0].rowNumber")).isEqualTo(2);
        assertThat(ana.text("$.evidence[0].catalogue.fileName")).isEqualTo("catalogue.csv");
        assertThat(bob.integer("$.summary.completed")).isZero();
        assertThat(bob.integer("$.summary.overdue")).isEqualTo(1);
        assertThat(bob.size("$.completed")).isZero();
        assertThat(bob.text("$.todo[0].id")).isEqualTo("C1");
        assertThat(bob.text("$.todo[0].origin")).isEqualTo("ENTRY_PLUS_DAYS");
        assertThat(bob.text("$.todo[0].state")).isEqualTo("Non-Compliant");
        assertThat(bob.text("$.todo[0].evidenceId")).isEqualTo(bob.text("$.evidence[0].id"));
    }

    @Test
    void financeIsForbiddenOnEveryEndpoint() throws Exception {
        List<String> paths = List.of(ME + "/home", ME + "/obligations", TEAM, TEAM + "/" + personId("ana"), DASHBOARD, PEOPLE,
                KPIS + "/COMPLIANCE_RATE/trace", AUDIT);

        for (String path : paths) {
            fetch(path, finance()).andExpect(status().isForbidden());
        }
    }

    @Test
    void rolesWithoutAccessAreForbidden() throws Exception {
        fetch(TEAM, employee("ana")).andExpect(status().isForbidden());
        fetch(TEAM, training()).andExpect(status().isForbidden());
        for (String path : TRAINING_ONLY) {
            fetch(path, manager("mgra")).andExpect(status().isForbidden());
            fetch(path, employee("ana")).andExpect(status().isForbidden());
        }
    }

    @Test
    void teamListsOnlyTheCallersDirectReports() throws Exception {
        Json team = json(fetch(TEAM, manager("mgra")).andExpect(status().isOk()));

        assertThat(team.text("$.manager")).isEqualTo("MGRA Example");
        assertThat(team.size("$.rows")).isEqualTo(2);
        assertThat(team.first("$.rows[?(@.name=='ANA Example')].state")).isEqualTo("Compliant");
        assertThat(team.first("$.rows[?(@.name=='ANA Example')].overdueCount")).isEqualTo("0");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].state")).isEqualTo("Non-Compliant");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].overdueCount")).isEqualTo("1");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].oldestOverdue")).isEqualTo("2026-02-04");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].jobTitle")).isEqualTo("Engineer");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].businessUnit")).isEqualTo("CACIB");
        assertThat(team.first("$.rows[?(@.name=='BOB Example')].employeeType")).isEqualTo("Internal");
        assertThat(team.decimal("$.summary.totalOverdueHours")).isEqualByComparingTo("2");
        assertThat(team.integer("$.summary.obligationsWithoutDuration")).isZero();
        assertThat(json(fetch(TEAM, manager("mgrb")).andExpect(status().isOk())).size("$.rows")).isEqualTo(1);
    }

    @Test
    void personDetailShowsObligationsOfADirectReport() throws Exception {
        Json detail = json(fetch(TEAM + "/" + personId("bob"), manager("mgra")).andExpect(status().isOk()));

        assertThat(detail.text("$.personId")).isEqualTo(personId("bob"));
        assertThat(detail.text("$.profile.team")).isEqualTo("Core");
        assertThat(detail.text("$.profile.entryDate")).isEqualTo("2026-01-05");
        assertThat(detail.text("$.profile.manager")).isEqualTo("MGRA Example");
        assertThat(detail.integer("$.headline.overdue")).isEqualTo(1);
        assertThat(detail.integer("$.headline.shortestThree")).isEqualTo(1);
        assertThat(detail.decimal("$.headline.shortestThreeHours")).isEqualByComparingTo("2");
        assertThat(detail.integer("$.recoveryPlan[0].rank")).isEqualTo(1);
        assertThat(detail.text("$.recoveryPlan[0].title")).isEqualTo("Ethics basics");
        assertThat(detail.text("$.obligations[0].kind")).isEqualTo("PIFOR");
        assertThat(detail.text("$.obligations[0].state")).isEqualTo("Non-Compliant");
        assertThat(detail.text("$.obligations[0].deadlineOrigin")).isEqualTo("ENTRY_PLUS_DAYS");
        assertThat(detail.isNull("$.obligations[0].completedOn")).isTrue();
    }

    @Test
    void managerCannotReadAnotherManagersReportNorLearnWhetherItExists() throws Exception {
        String outsideReport = fetch(TEAM + "/" + personId("cid"), manager("mgra")).andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String missing = fetch(TEAM + "/" + unknownId(), manager("mgra")).andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        assertThat(withoutCorrelation(outsideReport.replace(personId("cid"), "ID")))
                .isEqualTo(withoutCorrelation(missing.replace(unknownId().toString(), "ID")));
        fetch(TEAM + "/" + personId("mgra"), manager("mgrb")).andExpect(status().isNotFound());
    }

    @Test
    void trainingOpensTheDetailOfAnyActivePerson() throws Exception {
        Json bob = json(fetch(PEOPLE + "/" + personId("bob"), training()).andExpect(status().isOk()));
        Json managerView = json(fetch(TEAM + "/" + personId("bob"), manager("mgra")).andExpect(status().isOk()));

        assertThat(bob.text("$.person.id")).isEqualTo(personId("bob"));
        assertThat(bob.text("$.person.name")).isEqualTo("BOB Example");
        assertThat(bob.text("$.person.jobTitle")).isEqualTo("Engineer");
        assertThat(bob.text("$.person.businessUnit")).isEqualTo("CACIB");
        assertThat(bob.text("$.person.category")).isEqualTo("KLx_Int");
        assertThat(bob.text("$.person.state")).isEqualTo("Non-Compliant");
        assertThat(bob.integer("$.person.obligations")).isEqualTo(1);
        assertThat(bob.integer("$.person.nonCompliant")).isEqualTo(1);
        assertThat(bob.integer("$.person.atRisk")).isZero();
        assertThat(bob.integer("$.person.compliant")).isZero();
        assertThat(bob.text("$.referenceDate")).isEqualTo("2026-12-10");
        assertThat(bob.text("$.detail.personId")).isEqualTo(personId("bob"));
        assertThat(bob.text("$.detail.profile.team")).isEqualTo("Core");
        assertThat(bob.text("$.detail.profile.entryDate")).isEqualTo("2026-01-05");
        assertThat(bob.text("$.detail.profile.manager")).isEqualTo("MGRA Example");
        assertThat(bob.integer("$.detail.headline.overdue")).isEqualTo(1);
        assertThat(bob.size("$.detail.obligations")).isEqualTo(1);
        assertThat(bob.text("$.detail.obligations[0].courseId")).isEqualTo("C1");
        assertThat(bob.text("$.detail")).isEqualTo(managerView.text("$"));
    }

    @Test
    void trainingSeesNoManagerForAPersonWithoutOne() throws Exception {
        Json tina = json(fetch(PEOPLE + "/" + personId("tina"), training()).andExpect(status().isOk()));

        assertThat(tina.text("$.person.name")).isEqualTo("TINA Example");
        assertThat(tina.text("$.person.state")).isEqualTo("Non-Compliant");
        assertThat(tina.integer("$.person.obligations")).isEqualTo(1);
        assertThat(tina.text("$.detail.personId")).isEqualTo(personId("tina"));
        assertThat(tina.text("$.detail.profile.team")).isEqualTo("Core");
        assertThat(tina.isNull("$.detail.profile.manager")).isTrue();
        assertThat(tina.size("$.detail.obligations")).isEqualTo(1);
    }

    @Test
    void trainingGetsNotFoundForAnUnknownOrInactivePerson() throws Exception {
        Json missing = json(fetch(PEOPLE + "/" + unknownId(), training()).andExpect(status().isNotFound()));
        jdbc.update("UPDATE compliance.person_result SET active = false WHERE person_id = CAST(? AS uuid)", personId("cid"));
        Json inactive = json(fetch(PEOPLE + "/" + personId("cid"), training()).andExpect(status().isNotFound()));

        assertThat(missing.text("$.detail")).isEqualTo("Person not found.");
        assertThat(inactive.text("$.detail")).isEqualTo("Person not found.");
        fetch(PEOPLE + "/" + personId("cid") + "?scenarioId=" + unknownId(), training()).andExpect(status().isNotFound());
        fetch(PEOPLE + "/not-a-uuid", training()).andExpect(status().isBadRequest());
    }

    @Test
    void personDetailForTrainingIsForbiddenToOtherRolesAndRequiresAuthentication() throws Exception {
        String path = PEOPLE + "/" + personId("bob");

        for (var user : List.of(employee("bob"), manager("mgra"), finance())) {
            fetch(path, user).andExpect(status().isForbidden());
        }
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void dashboardSummarizesTheCompanyByDefault() throws Exception {
        Json dashboard = json(fetch(DASHBOARD, training()).andExpect(status().isOk()));

        assertThat(dashboard.text("$.referenceDate")).isEqualTo("2026-12-10");
        assertThat(dashboard.text("$.interval.from")).isEqualTo("2026-01-01");
        assertThat(dashboard.text("$.interval.to")).isEqualTo("2026-12-10");
        assertThat(dashboard.text("$.coverage.ifcamExtract")).isNull();
        assertThat(dashboard.integer("$.scopes.all.headline.compliant")).isEqualTo(1);
        assertThat(dashboard.integer("$.scopes.all.headline.nonCompliant")).isEqualTo(5);
        assertThat(dashboard.integer("$.scopes.all.headline.atRisk")).isZero();
        assertThat(dashboard.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(dashboard.decimal("$.scopes.all.headline.rate")).isEqualByComparingTo("16.67");
        assertThat(dashboard.decimal("$.scopes.all.headline.hoursToClear")).isEqualByComparingTo("10");
        assertThat(dashboard.integer("$.scopes.all.headline.obligations.total")).isEqualTo(6);
        assertThat(dashboard.integer("$.scopes.all.headline.obligations.count")).isEqualTo(1);
        assertThat(dashboard.decimal("$.scopes.all.headline.obligations.courseRate.from")).isEqualByComparingTo("16.67");
        assertThat(dashboard.integer("$.scopes.all.status.completed")).isEqualTo(1);
        assertThat(dashboard.first("$.scopes.all.kpis[?(@.key=='hours')].value")).isEqualTo("2.5");
        assertThat(dashboard.size("$.scopes.all.kpis[?(@.key=='req' && @.value==null)]")).isZero();
        assertThat(dashboard.first("$.scopes.all.kpis[?(@.key=='comp')].kpi")).isEqualTo("EMPLOYEE_RATE");
        assertThat(dashboard.size("$.businessUnits")).isEqualTo(1);
        assertThat(dashboard.text("$.businessUnits[0].name")).isEqualTo("CACIB");
        assertThat(dashboard.integer("$.businessUnits[0].activePeople")).isEqualTo(6);
        assertThat(dashboard.integer("$.businessUnits[0].determinable")).isEqualTo(6);
        assertThat(dashboard.decimal("$.businessUnits[0].hoursPerNonCompliant")).isEqualByComparingTo("2");
    }

    @Test
    void dashboardNarrowsByBusinessUnitCategoryAndPerson() throws Exception {
        Json byUnit = json(fetch(DASHBOARD + "?bu=CACIB", training()).andExpect(status().isOk()));
        Json byCategory = json(fetch(DASHBOARD + "?category=KLx_Ext", training()).andExpect(status().isOk()));
        Json byPerson = json(fetch(DASHBOARD + "?personId=" + personId("bob"), training()).andExpect(status().isOk()));

        assertThat(byUnit.integer("$.scopes.cacib.headline.population")).isEqualTo(6);
        assertThat(byUnit.isNull("$.scopes.cacib.headline.obligations.courseRate")).isTrue();
        assertThat(byCategory.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(byCategory.integer("$.scopes.category-klx-ext.headline.population")).isZero();
        assertThat(byCategory.isNull("$.scopes.category-klx-ext.headline.rate")).isTrue();
        assertThat(byPerson.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(byPerson.integer("$.scopes.person-" + personId("bob") + ".headline.nonCompliant")).isEqualTo(1);
        assertThat(byPerson.integer("$.scopes.person-" + personId("bob") + ".headline.population")).isEqualTo(1);
        assertThat(byPerson.integer("$.scopes.person-" + personId("bob") + ".status.completed")).isZero();
        assertThat(byPerson.size("$.scopes.person-" + personId("bob") + ".kpis")).isEqualTo(9);
        fetch(DASHBOARD + "?personId=" + unknownId(), training()).andExpect(status().isNotFound());
        fetch(DASHBOARD + "?scenarioId=" + unknownId(), training()).andExpect(status().isNotFound());
    }

    @Test
    void dashboardReturnsTheCompanyAndCacibScopesAndOneScopeForTheRequestedUnit() throws Exception {
        Json byDefault = json(fetch(DASHBOARD, training()).andExpect(status().isOk()));
        Json byUnit = json(fetch(DASHBOARD + "?bu=Nowhere Else", training()).andExpect(status().isOk()));

        assertThat(byDefault.integer("$.scopes.cacib.headline.population")).isEqualTo(6);
        assertThat(byDefault.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(byUnit.integer("$.scopes.all.headline.population")).isEqualTo(6);
        assertThat(byUnit.integer("$.scopes.cacib.headline.population")).isEqualTo(6);
        assertThat(byUnit.integer("$.scopes.nowhere-else.headline.population")).isZero();
    }

    @Test
    void dashboardRateKpisCarryNumeratorAndDenominatorAndBusinessUnitsComeFromTheRates() throws Exception {
        Json dashboard = json(fetch(DASHBOARD, training()).andExpect(status().isOk()));

        assertThat(dashboard.first("$.scopes.all.kpis[?(@.key=='rate')].rows[0].label")).isEqualTo("Numerator");
        assertThat(dashboard.first("$.scopes.all.kpis[?(@.key=='rate')].rows[1].label")).isEqualTo("Denominator");
        assertThat(dashboard.integer("$.businessUnits[0].compliant")).isEqualTo(1);
        assertThat(dashboard.integer("$.businessUnits[0].determinable")).isEqualTo(6);
        assertThat(dashboard.decimal("$.businessUnits[0].compliantRate")).isEqualByComparingTo("16.67");
    }

    @Test
    void kpiTraceAcceptsTheFrontendKeyAsWellAsTheCode() throws Exception {
        Json byKey = json(fetch(KPIS + "/comp/trace", training()).andExpect(status().isOk()));
        Json byCode = json(fetch(KPIS + "/EMPLOYEE_RATE/trace", training()).andExpect(status().isOk()));
        Json hours = json(fetch(KPIS + "/hours/trace", training()).andExpect(status().isOk()));

        assertThat(byKey.text("$.kpi")).isEqualTo("EMPLOYEE_RATE");
        assertThat(byKey.integer("$.records.totalItems")).isEqualTo(byCode.integer("$.records.totalItems"));
        assertThat(hours.text("$.kpi")).isEqualTo("TOTAL_TRAINING_HOURS");
        assertThat(hours.integer("$.records.totalItems")).isEqualTo(1);
    }

    @Test
    void peopleArePagedAndFiltered() throws Exception {
        Json firstPage = json(fetch(PEOPLE + "?size=4", training()).andExpect(status().isOk()));
        Json byState = json(fetch(PEOPLE + "?state=COMPLIANT", training()).andExpect(status().isOk()));
        Json byQuery = json(fetch(PEOPLE + "?q=BOB", training()).andExpect(status().isOk()));
        Json byNameTokens = json(fetch(PEOPLE + "?q=Bob Ex", training()).andExpect(status().isOk()));
        Json byReversedTokens = json(fetch(PEOPLE + "?q=Ex Bob", training()).andExpect(status().isOk()));

        assertThat(firstPage.integer("$.totalItems")).isEqualTo(6);
        assertThat(firstPage.integer("$.totalPages")).isEqualTo(2);
        assertThat(firstPage.size("$.items")).isEqualTo(4);
        assertThat(byState.integer("$.totalItems")).isEqualTo(1);
        assertThat(byState.text("$.items[0].name")).isEqualTo("ANA Example");
        assertThat(byState.text("$.items[0].state")).isEqualTo("Compliant");
        assertThat(byQuery.integer("$.totalItems")).isEqualTo(1);
        assertThat(byNameTokens.integer("$.totalItems")).isEqualTo(1);
        assertThat(byNameTokens.text("$.items[0].businessUnit")).isEqualTo("CACIB");
        assertThat(byReversedTokens.integer("$.totalItems")).isZero();
        assertThat(byQuery.text("$.items[0].businessUnit")).isEqualTo("CACIB");
        assertThat(byQuery.integer("$.items[0].nonCompliant")).isEqualTo(1);
        fetch(PEOPLE + "?size=101", training()).andExpect(status().isBadRequest());
        fetch(PEOPLE + "?size=0", training()).andExpect(status().isBadRequest());
        fetch(PEOPLE + "?state=SLEEPING", training()).andExpect(status().isBadRequest());
    }

    @Test
    void complianceRateTraceListsEveryObligationWithItsProvenance() throws Exception {
        Json trace = json(fetch(KPIS + "/COMPLIANCE_RATE/trace", training()).andExpect(status().isOk()));

        assertThat(trace.integer("$.numerator")).isEqualTo(1);
        assertThat(trace.integer("$.denominator")).isEqualTo(6);
        assertThat(trace.decimal("$.value")).isEqualByComparingTo("16.67");
        assertThat(trace.integer("$.records.totalItems")).isEqualTo(6);
        assertThat(trace.size("$.records.items[?(@.inNumerator==true)]")).isEqualTo(1);
        assertThat(trace.first("$.records.items[?(@.inNumerator==true)].status")).isEqualTo("Compliant");
        assertThat(trace.first("$.records.items[?(@.inNumerator==true)].sources[0].fileName")).isEqualTo("supplementary.csv");
        assertThat(trace.first("$.records.items[?(@.inNumerator==false)].courseId")).isEqualTo("C1");
    }

    @Test
    void employeeRateTraceListsApplicablePeopleWithTheirHrRow() throws Exception {
        Json trace = json(fetch(KPIS + "/EMPLOYEE_RATE/trace?scopeType=BU&scopeKey=CACIB&size=2", training()).andExpect(status().isOk()));

        assertThat(trace.integer("$.numerator")).isEqualTo(1);
        assertThat(trace.integer("$.denominator")).isEqualTo(6);
        assertThat(trace.integer("$.records.totalItems")).isEqualTo(6);
        assertThat(trace.size("$.records.items")).isEqualTo(2);
        assertThat(trace.text("$.records.items[0].type")).isEqualTo("PERSON");
        assertThat(trace.text("$.records.items[0].sources[0].fileName")).isEqualTo("hr.xlsx");
    }

    @Test
    void courseRateTraceNeedsACourseScope() throws Exception {
        Json trace = json(fetch(KPIS + "/TRAINING_RATE/trace?scopeType=COURSE&scopeKey=C1", training()).andExpect(status().isOk()));

        assertThat(trace.integer("$.numerator")).isEqualTo(1);
        assertThat(trace.integer("$.denominator")).isEqualTo(6);
        fetch(KPIS + "/TRAINING_RATE/trace", training()).andExpect(status().isBadRequest());
        fetch(KPIS + "/COMPLIANCE_RATE/trace?scopeType=COURSE&scopeKey=C1", training()).andExpect(status().isBadRequest());
    }

    @Test
    void activityKpiTraceListsTheRecordsBehindTheNumber() throws Exception {
        Json trace = json(fetch(KPIS + "/TOTAL_TRAINING_HOURS/trace", training()).andExpect(status().isOk()));

        assertThat(trace.decimal("$.value")).isEqualByComparingTo("2.5");
        assertThat(trace.isNull("$.numerator")).isTrue();
        assertThat(trace.integer("$.records.totalItems")).isEqualTo(1);
        assertThat(trace.text("$.records.items[0].type")).isEqualTo("ACTIVITY");
        assertThat(trace.text("$.records.items[0].status")).isEqualTo("Completed");
        assertThat(trace.decimal("$.records.items[0].hours")).isEqualByComparingTo("2.5");
        assertThat(trace.text("$.records.items[0].sources[0].fileName")).isEqualTo("supplementary.csv");
        assertThat(trace.integer("$.records.items[0].sources[0].rowNumber")).isEqualTo(2);
    }

    @Test
    void unknownOrUnavailableKpisAndBadScopesAreRejected() throws Exception {
        fetch(KPIS + "/NOT_A_KPI/trace", training()).andExpect(status().isNotFound());
        fetch(KPIS + "/TRAINING_REQUESTS/trace", training()).andExpect(status().isNotFound());
        fetch(KPIS + "/COMPLIANCE_RATE/trace?scopeType=BU", training()).andExpect(status().isBadRequest());
        fetch(KPIS + "/COMPLIANCE_RATE/trace?scopeType=BU&scopeKey=Nowhere", training()).andExpect(status().isNotFound());
        fetch(KPIS + "/COMPLIANCE_RATE/trace?scopeType=GALAXY", training()).andExpect(status().isBadRequest());
        fetch(KPIS + "/COMPLIANCE_RATE/trace?size=101", training()).andExpect(status().isBadRequest());
    }

    @Test
    void auditListsEventsNewestFirstWithinTheRequestedDates() throws Exception {
        Json all = json(fetch(AUDIT, training()).andExpect(status().isOk()));
        Json none = json(fetch(AUDIT + "?from=2000-01-01&to=2000-01-02", training()).andExpect(status().isOk()));

        assertThat(all.integer("$.totalItems")).isEqualTo(count("audit_event"));
        assertThat(all.size("$.entries")).isGreaterThan(0);
        assertThat(all.first("$.entries[?(@.eventType=='CALCULATION_RUN')].role")).isEqualTo("System");
        assertThat(all.text("$.entries[0].time")).matches("\\d\\d:\\d\\d");
        assertThat(all.first("$.entries[?(@.eventType=='CALCULATION_RUN')].event")).isEqualTo("calculation.run");
        assertThat(all.first("$.entries[?(@.eventType=='CALCULATION_RUN')].period")).isEqualTo("2026-01-01/2026-12-10");
        assertThat(all.size("$.entries[?(@.eventType=='IMPORT_COMPLETED' && @.sourceFile=='hr.xlsx, structures.xlsx, groups.xlsx, mapping.csv, catalogue.csv, supplementary.csv')]")).isEqualTo(1);
        assertThat(all.first("$.entries[?(@.eventType=='IMPORT_COMPLETED')].event")).isEqualTo("import.completed");
        assertThat(none.integer("$.totalItems")).isZero();
        fetch(AUDIT + "?from=2026-02-01&to=2026-01-01", training()).andExpect(status().isBadRequest());
        fetch(AUDIT + "?size=101", training()).andExpect(status().isBadRequest());
    }

    private static String withoutCorrelation(String body) {
        return body.replaceAll("\"correlationId\":\"[^\"]*\"", "");
    }

    private int hrRowOf(String name) {
        Integer row = jdbc.queryForObject("SELECT last_row_number FROM compliance.source_record WHERE dataset_type = 'HR_EMPLOYEES' "
                + "AND natural_key = ?", Integer.class, name + "@example.invalid");
        return row == null ? 0 : row;
    }
}
