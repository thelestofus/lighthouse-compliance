package com.lighthouse.compliance.ifcam.domain;

import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.hr;
import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.inactive;
import static com.lighthouse.compliance.ifcam.domain.IfcamFixtures.previous;
import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.calculation.domain.MovementInput;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ChangeOriginTest {

    private static final String PRM = "prm@example.invalid";
    private static final String MANAGER = "mgr@example.invalid";

    private static SourceRef ref(String file, int row) {
        return new SourceRef(file, row);
    }

    private static IfcamInputs inputs() {
        List<Map<String, String>> previous = List.of(
                previous("IPRM", PRM, "Pat Prm", "K001", "KLx_Int", "KLx_CACIB", "PRM", "01/01/2020", "", "GRB|GRC|GRD"),
                previous("I2", MANAGER, "Max Mgr", "K002", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2021", "IPRM", "GRB|GRC"),
                previous("I3", "dan@example.invalid", "Dan Parted", "K004", "KLx_Int", "KLx_CACIB", "Consultant", "01/01/2022", "I2",
                        "GRB|GRC"),
                previous("I6", "old@example.invalid", "Ina Tern", "X006", "KLx_Ext", "KLx_CACIB", "Consultant", "15/01/2024", "I2",
                        "GRC"),
                previous("I10", "dora@example.invalid", "Dora Data", "K010", "KLx_Int", "KLx_CACIB", "Project Manager", "01/01/2022",
                        "I2", "GRB|GRC"));
        List<Map<String, String>> people = List.of(
                hr("Pat Prm", PRM, "Internal", "K001", "CACIB", "PRM", "PRM", "2020-01-01", ""),
                hr("Max Mgr", MANAGER, "Internal", "K002", "CACIB", "Consultant", "Consultant", "2021-01-01", PRM),
                inactive(hr("Dan Parted", "dan@example.invalid", "Internal", "K004", "CACIB", "Consultant", "Consultant", "2022-01-01",
                        MANAGER)),
                hr("Ina Tern", "old@example.invalid", "External", "X006", "CACIB", "Consultant", "Consultant", "2024-01-15", MANAGER),
                hr("Dora Data", "dora@example.invalid", "Internal", "K010", "CACIB", "Consultant", "Senior Specialist", "2022-01-01",
                        MANAGER),
                hr("Nina New Joiner", "new@example.invalid", "Internal", "K900", "AZQORE", "Consultant", "Analyst", "2026-12-02",
                        MANAGER));
        List<MovementInput> movements = List.of(
                new MovementInput("M1", "2026-12-02", "old@example.invalid", "{\"Email K Lx\":\"ina@example.invalid\","
                        + "\"Employee Type\":\"Internal\",\"Internal KLx\":\"K006\",\"External KLx\":null,"
                        + "\"Internalization Date\":\"2026-12-02\"}"));
        IfcamLineage lineage = new IfcamLineage(
                List.of(Optional.of(ref("directory.csv", 2)), Optional.of(ref("directory.csv", 3)), Optional.of(ref("directory.csv", 4)),
                        Optional.of(ref("directory.csv", 5)), Optional.empty()),
                List.of(Optional.of(ref("hr.xlsx", 2)), Optional.of(ref("hr.xlsx", 3)), Optional.of(ref("hr.xlsx", 4)),
                        Optional.of(ref("hr.xlsx", 5)), Optional.of(ref("hr.xlsx", 6)), Optional.of(ref("hr.xlsx", 7))),
                List.of(Optional.of(ref("movements.csv", 9))));
        return new IfcamInputs(previous, people, movements, IfcamFixtures.structures(), IfcamFixtures.piforGroups(), lineage);
    }

    private static List<FieldChange> changesOf(String externalId) {
        return new DirectorySynchronizer(IfcamFixtures.RULES, IfcamFixtures.PARAMETERS).synchronize(inputs()).changes().stream()
                .filter(change -> change.externalId().equals(externalId)).toList();
    }

    @Test
    void aMovementCausedChangeCarriesTheMovementIdAndItsFileRow() {
        List<FieldChange> changes = changesOf("I6");
        assertThat(changes).isNotEmpty().allSatisfy(change -> {
            assertThat(change.origin().movementId()).contains("M1");
            assertThat(change.origin().source()).contains(ref("movements.csv", 9));
        });
    }

    @Test
    void aChangeExplainedOnlyByHrCarriesTheHrFileRowAndNoMovement() {
        List<FieldChange> changes = changesOf("I10");
        assertThat(changes).hasSize(1).allSatisfy(change -> {
            assertThat(change.cause()).isEqualTo("HR_REFRESH");
            assertThat(change.origin().movementId()).isEmpty();
            assertThat(change.origin().source()).contains(ref("hr.xlsx", 6));
        });
    }

    @Test
    void aNewJoinerPointsToTheHrRow() {
        assertThat(changesOf("NEW-K900")).singleElement().satisfies(change -> {
            assertThat(change.origin().movementId()).isEmpty();
            assertThat(change.origin().source()).contains(ref("hr.xlsx", 7));
        });
    }

    @Test
    void aDepartureCarriesThePreviousDirectoryRow() {
        assertThat(changesOf("I3")).singleElement().satisfies(change -> {
            assertThat(change.cause()).isEqualTo("DEPARTURE");
            assertThat(change.origin().movementId()).isEmpty();
            assertThat(change.origin().source()).contains(ref("directory.csv", 4));
        });
    }

    @Test
    void missingLineageLeavesTheOriginEmptyWithoutChangingTheCause() {
        IfcamInputs source = inputs();
        IfcamInputs bare = new IfcamInputs(source.previousDirectory(), source.hrRows(), source.movements(), source.structureRows(),
                source.piforGroupRows());
        List<FieldChange> changes = new DirectorySynchronizer(IfcamFixtures.RULES, IfcamFixtures.PARAMETERS).synchronize(bare).changes();
        assertThat(changes).filteredOn(change -> change.externalId().equals("I10")).singleElement().satisfies(change -> {
            assertThat(change.cause()).isEqualTo("HR_REFRESH");
            assertThat(change.origin().source()).isEmpty();
        });
        assertThat(changes).filteredOn(change -> change.externalId().equals("I6")).allSatisfy(change -> {
            assertThat(change.origin().movementId()).contains("M1");
            assertThat(change.origin().source()).isEmpty();
        });
    }
}
