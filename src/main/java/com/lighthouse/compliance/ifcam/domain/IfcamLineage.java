package com.lighthouse.compliance.ifcam.domain;

import java.util.List;
import java.util.Optional;

public record IfcamLineage(List<Optional<SourceRef>> previousDirectory, List<Optional<SourceRef>> hrRows, List<Optional<SourceRef>> movements) {

    public static IfcamLineage none() {
        return new IfcamLineage(List.of(), List.of(), List.of());
    }
}
