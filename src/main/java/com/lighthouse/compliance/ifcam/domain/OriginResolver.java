package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.EmailAddress;
import com.lighthouse.compliance.calculation.domain.HrColumns;
import com.lighthouse.compliance.calculation.domain.MovementInput;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

final class OriginResolver {

    private final Map<String, SourceRef> previousByExternalId;
    private final Map<String, SourceRef> hrByPersonKey;
    private final Map<String, SourceRef> movementById;

    private OriginResolver(Map<String, SourceRef> previousByExternalId, Map<String, SourceRef> hrByPersonKey,
            Map<String, SourceRef> movementById) {
        this.previousByExternalId = previousByExternalId;
        this.hrByPersonKey = hrByPersonKey;
        this.movementById = movementById;
    }

    static OriginResolver of(IfcamInputs inputs, List<DirectoryRow> previousRows) {
        IfcamLineage lineage = inputs.lineage();
        return new OriginResolver(
                index(previousRows, lineage.previousDirectory(), DirectoryRow::externalId, false),
                index(inputs.hrRows(), lineage.hrRows(), row -> EmailAddress.normalize(row.get(HrColumns.EMAIL_KLX)), true),
                index(inputs.movements(), lineage.movements(), MovementInput::id, false));
    }

    ChangeOrigin of(Slot slot, String movementId) {
        if (movementId != null) {
            return new ChangeOrigin(Optional.of(movementId), Optional.ofNullable(movementById.get(movementId)));
        }
        if (slot.state() == SlotState.REMOVED) {
            return new ChangeOrigin(Optional.empty(), Optional.ofNullable(previousByExternalId.get(slot.externalId())));
        }
        return new ChangeOrigin(Optional.empty(), slot.person().map(person -> hrByPersonKey.get(person.key())));
    }

    private static <T> Map<String, SourceRef> index(List<T> records, List<Optional<SourceRef>> refs, Function<T, String> key,
            boolean lastWins) {
        Map<String, SourceRef> index = new HashMap<>();
        for (int position = 0; position < Math.min(records.size(), refs.size()); position++) {
            String id = key.apply(records.get(position));
            if (!id.isEmpty() && (lastWins || !index.containsKey(id))) {
                refs.get(position).ifPresent(ref -> index.put(id, ref));
            }
        }
        return index;
    }
}
