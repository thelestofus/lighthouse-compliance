package com.lighthouse.compliance.calculation.domain;

import java.util.List;
import java.util.Map;

public record PiforAssignment(Map<String, String> groupByPerson, List<Finding> findings) {
}
