package com.lighthouse.compliance.ifcam.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class ChangeCalculator {

    private static final String NEW_JOINER = "NEW_JOINER";
    private static final String DEPARTURE = "DEPARTURE";
    private static final String HR_REFRESH = "HR_REFRESH";

    private ChangeCalculator() {
    }

    static List<FieldChange> calculate(List<Slot> slots, Map<String, String> movementByPersonKey,
            OriginResolver origins) {
        List<FieldChange> changes = new ArrayList<>();
        for (Slot slot : slots) {
            String movement = slot.person().map(person -> movementByPersonKey.get(person.key())).orElse(null);
            ChangeOrigin origin = origins.of(slot, movement);
            if (slot.previous().isEmpty()) {
                changes.add(new FieldChange(slot.externalId(), ChangeAction.Added, FieldChange.ALL_FIELDS, "", RowJson.of(slot.row()),
                        movement == null ? NEW_JOINER : movement, origin));
            } else if (slot.state() == SlotState.REMOVED) {
                changes.add(new FieldChange(slot.externalId(), ChangeAction.Removed, FieldChange.ALL_FIELDS,
                        RowJson.of(slot.previous().get()), "", movement == null ? DEPARTURE : movement, origin));
            } else {
                modifications(slot, movement == null ? HR_REFRESH : movement, origin, changes);
            }
        }
        return changes;
    }

    private static void modifications(Slot slot, String cause, ChangeOrigin origin, List<FieldChange> changes) {
        DirectoryRow previous = slot.previous().orElseThrow();
        for (String column : DirectoryColumns.ALL) {
            if (!column.equals(DirectoryColumns.EXTERNAL_ID) && !previous.get(column).equals(slot.row().get(column))) {
                changes.add(new FieldChange(slot.externalId(), ChangeAction.Modified, column, previous.get(column),
                        slot.row().get(column), cause, origin));
            }
        }
    }
}
