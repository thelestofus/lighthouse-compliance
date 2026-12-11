package com.lighthouse.compliance.ifcam.domain;

import java.util.List;
import java.util.Map;

public record NormalizedDirectory(List<DirectoryRow> rows, Map<NormalizationKind, Integer> diagnostics) {
}
