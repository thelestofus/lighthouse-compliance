package com.lighthouse.compliance.ifcam.domain;

import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.hr;
import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.inactive;
import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.previous;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.lighthouse.compliance.calculation.domain.MovementInput;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DirectorySynchronizerTest {

    private static final String PRM = "prm@example.invalid";
    private static final String MANAGER = "mgr@example.invalid";
    private static final String DEPARTED = "dan@example.invalid";

    private static IfcamInputs inputs() {
        List<Map<String, String>> previous = List.of(
                previous("IPRM", PRM, "Pat Prm", "K001", "KLx_Int", "KLx_CACIB", "PRM", "01/01/2020", "", "GRB|GRC|GRD"),
                previous("I2", MANAGER, "Max Mgr", "K002", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2021", "IPRM", "GRB|GRC"),
                previous("I1", "una@example.invalid", "Una Changed", "K003", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I2",
                        " GRC|GRB|GRB "),
                previous("I3", DEPARTED, "Dan Parted", "K004", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I2", "GRB|GRC"),
                previous("I4", "abe@example.invalid", "Abe Sent", "K005", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I2",
                        "GRB|GRC"),
                previous("I5", "uno@example.invalid", "Uno Known", "K008", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I2",
                        "GRB|GRC"),
                previous("I6", "old@example.invalid", "Ina Tern", "X006", "KLx_Ext", "KLx_CACIB", "Consultant", "15/01/2024", "I2",
                        "GRC"),
                previous("I7", "mia@example.invalid", "Mia Nager", "K007", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "IPRM",
                        "GRB|GRC"),
                previous("I8", "bea@example.invalid", "Bea Ucha", "K009", "KLx_Int", "KLx_AZQORE", "Consultant", "01/01/2022", "I2",
                        "GRA|GRB|GRC"),
                previous("I10", "dora@example.invalid", "Dora Data", "K010", "KLx_Int", "KLx_CACIB", "Project Manager", "01/01/2022",
                        "I2", "GRB|GRC"),
                previous("I11", "cy1@example.invalid", "Cy Cleone", "K011", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I12",
                        "GRB|GRC"),
                previous("I12", "cy2@example.invalid", "Cy Cletwo", "K012", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I11",
                        "GRB|GRC"),
                previous("I13", "fay@example.invalid", "Fay Back", "K013", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I99",
                        "GRB|GRC"),
                previous("I14", "mo@example.invalid", "Mo Ved", "K014", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I3",
                        "GRB|GRC"));
        List<Map<String, String>> people = List.of(
                hr("Pat Prm", PRM, "Internal", "K001", "CACIB", "PRM", "PRM", "2020-01-01", ""),
                hr("Max Mgr", MANAGER, "Internal", "K002", "CACIB", "Consultant", "Consultant", "2021-01-01", PRM),
                hr("Una Changed", "una@example.invalid", "Internal", "K003", "CACIB", "Consultant", "Consultant", "2022-01-01", MANAGER),
                inactive(hr("Dan Parted", DEPARTED, "Internal", "K004", "CACIB", "Consultant", "Consultant", "2022-01-01", MANAGER)),
                hr("Nina New Joiner", "new@example.invalid", "Internal", "K900", "AZQORE", "Consultant", "Analyst", "2026-12-02",
                        MANAGER),
                hr("Uno Known", "uno@example.invalid", "Internal", "K008", "Nowhere", "Consultant", "Consultant", "2022-01-01", MANAGER),
                hr("Quin Tine", "quin@example.invalid", "Internal", "K901", "Nowhere", "Consultant", "Analyst", "2026-12-02", MANAGER),
                hr("Ina Tern", "old@example.invalid", "External", "X006", "CACIB", "Consultant", "Consultant", "2024-01-15", MANAGER),
                hr("Mia Nager", "mia@example.invalid", "Internal", "K007", "CACIB", "Consultant", "Consultant", "2022-01-01", PRM),
                hr("Bea Ucha", "bea@example.invalid", "Internal", "K009", "AZQORE", "Consultant", "Consultant", "2022-01-01", MANAGER),
                hr("Dora Data", "dora@example.invalid", "Internal", "K010", "CACIB", "Consultant", "Senior Specialist", "2022-01-01",
                        MANAGER),
                hr("Cy Cleone", "cy1@example.invalid", "Internal", "K011", "CACIB", "Consultant", "Consultant", "2022-01-01",
                        "cy2@example.invalid"),
                hr("Cy Cletwo", "cy2@example.invalid", "Internal", "K012", "CACIB", "Consultant", "Consultant", "2022-01-01",
                        "cy1@example.invalid"),
                hr("Fay Back", "fay@example.invalid", "Internal", "K013", "CACIB", "Consultant", "Consultant", "2022-01-01",
                        "outside@example.invalid"),
                hr("Mo Ved", "mo@example.invalid", "Internal", "K014", "CACIB", "Consultant", "Consultant", "2022-01-01", DEPARTED));
        List<MovementInput> movements = List.of(
                new MovementInput("M1", "2026-12-02", "old@example.invalid", "{\"Email K Lx\":\"ina@example.invalid\","
                        + "\"Employee Type\":\"Internal\",\"Internal KLx\":\"K006\",\"External KLx\":null,"
                        + "\"Internalization Date\":\"2026-12-02\"}"),
                new MovementInput("M2", "2026-12-02", "mia@example.invalid", "{\"Manager Email\":\"" + MANAGER + "\"}"),
                new MovementInput("M3", "2026-12-02", "bea@example.invalid", "{\"Business Unit\":\"CACIB\"}"));
        return new IfcamInputs(previous, people, movements, IfcamFixtures.structures(), IfcamFixtures.piforGroups());
    }

    private static Reconciliation run() {
        return new DirectorySynchronizer(IfcamFixtures.RULES, IfcamFixtures.PARAMETERS).synchronize(inputs());
    }

    private static byte[] golden(String name) {
        try (InputStream stream = DirectorySynchronizerTest.class.getResourceAsStream("/ifcam/" + name)) {
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Test
    void directoryMatchesTheGoldenFileByteForByte() {
        assertThat(DirectoryCsv.write(run().directory())).isEqualTo(golden("golden-directory.csv"));
    }

    @Test
    void changeReportMatchesTheGoldenFileByteForByte() {
        assertThat(ChangeReportCsv.write(run().changes())).isEqualTo(golden("golden-change-report.csv"));
    }

    @Test
    void aSecondRunProducesIdenticalFiles() {
        Reconciliation first = run();
        Reconciliation second = run();
        assertThat(DirectoryCsv.write(second.directory())).isEqualTo(DirectoryCsv.write(first.directory()));
        assertThat(ChangeReportCsv.write(second.changes())).isEqualTo(ChangeReportCsv.write(first.changes()));
    }

    @Test
    void countsEveryOutcome() {
        Reconciliation result = run();
        assertThat(result.kept()).isEqualTo(13);
        assertThat(result.added()).isEqualTo(1);
        assertThat(result.removed()).isEqualTo(1);
        assertThat(result.quarantined()).isEqualTo(1);
    }

    @Test
    void reportsEveryExceptionWithItsCode() {
        assertThat(run().exceptions()).extracting(SyncException::externalId, SyncException::code).containsExactly(
                tuple("I4", ExceptionCode.ABSENT_FROM_HR),
                tuple("I5", ExceptionCode.UNKNOWN_BU_PRESERVED),
                tuple("NEW-K901", ExceptionCode.UNKNOWN_BU_QUARANTINED),
                tuple("IPRM", ExceptionCode.MANAGER_EMPTY),
                tuple("I11", ExceptionCode.MANAGER_CYCLE));
    }

    @Test
    void schemaNormalizationIsReportedAsDiagnosticsAndNeverAsChanges() {
        Reconciliation result = run();
        assertThat(result.normalization()).containsExactlyInAnyOrderEntriesOf(Map.of(
                NormalizationKind.HEADER_RENAMED, 5,
                NormalizationKind.COLUMNS_ADDED, 14,
                NormalizationKind.TEXT_TRIMMED, 1,
                NormalizationKind.PIFOR_TOKENS_NORMALIZED, 1));
        assertThat(result.changes()).noneMatch(change -> change.externalId().equals("I1"));
    }

    @Test
    void attributesEachChangeToItsMovementOrReason() {
        assertThat(run().changes()).extracting(FieldChange::externalId, FieldChange::cause).containsOnly(
                tuple("I3", "DEPARTURE"), tuple("I6", "M1"), tuple("I7", "M2"), tuple("I8", "M3"), tuple("I10", "HR_REFRESH"),
                tuple("I11", "HR_REFRESH"), tuple("I13", "HR_REFRESH"), tuple("I14", "HR_REFRESH"), tuple("NEW-K900", "NEW_JOINER"));
    }

    @Test
    void rejectsGeneratedIdsThatCollide() {
        IfcamInputs colliding = new IfcamInputs(List.of(), List.of(
                hr("Ann One", "one@example.invalid", "Internal", "K700", "CACIB", "Consultant", "Analyst", "2026-12-02", ""),
                hr("Bob Two", "two@example.invalid", "External", "K700", "CACIB", "Consultant", "Analyst", "2026-12-02", "")),
                List.of(), IfcamFixtures.structures(), IfcamFixtures.piforGroups());
        Reconciliation result = new DirectorySynchronizer(IfcamFixtures.RULES, IfcamFixtures.PARAMETERS).synchronize(colliding);
        assertThat(result.directory()).isEmpty();
        assertThat(result.exceptions()).extracting(SyncException::code)
                .containsExactly(ExceptionCode.GENERATED_ID_CONFLICT, ExceptionCode.GENERATED_ID_CONFLICT);
    }

    @Test
    void rewritesAnEmptyHrManagerWithTheFallbackWhenThePolicyIsFallback() {
        IfcamRules fallbackPolicy = new IfcamRules("IPRM", "NEW-", "462", "Apprenant", "2", "Job Title", EmptyManagerPolicy.FALLBACK);
        IfcamInputs source = inputs();
        List<Map<String, String>> people = source.hrRows().stream()
                .map(row -> row.get("Email K Lx").equals("una@example.invalid") ? IfcamFixtures.map(row, "Manager Email", "") : row)
                .toList();
        IfcamInputs withEmptyManager = new IfcamInputs(source.previousDirectory(), people, source.movements(), source.structureRows(),
                source.piforGroupRows());
        Reconciliation result = new DirectorySynchronizer(fallbackPolicy, IfcamFixtures.PARAMETERS).synchronize(withEmptyManager);
        assertThat(result.changes()).anyMatch(change -> change.externalId().equals("I1")
                && change.field().equals("ManagerExternalId#") && change.after().equals("IPRM"));
    }
}
