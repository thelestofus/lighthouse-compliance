package com.lighthouse.compliance.ifcam.domain;

import java.util.Optional;

public record ChangeOrigin(Optional<String> movementId, Optional<SourceRef> source) {
}
