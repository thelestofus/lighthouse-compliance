package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.PersonProfile;
import java.util.Optional;

record Slot(Optional<DirectoryRow> previous, Optional<PersonProfile> person, DirectoryRow row, SlotState state) {

    static Slot existing(DirectoryRow previous, Optional<PersonProfile> person, DirectoryRow row, SlotState state) {
        return new Slot(Optional.of(previous), person, row, state);
    }

    static Slot added(PersonProfile person, DirectoryRow row) {
        return new Slot(Optional.empty(), Optional.of(person), row, SlotState.REFRESHED);
    }

    String externalId() {
        return row.externalId();
    }

    boolean exported() {
        return state != SlotState.REMOVED;
    }

    Slot withRow(DirectoryRow changed) {
        return new Slot(previous, person, changed, state);
    }
}
