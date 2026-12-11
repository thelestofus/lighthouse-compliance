package com.lighthouse.compliance.calculation.domain;

import java.util.List;

public record ObligationPlan(List<Obligation> obligations, List<Finding> findings) {
}
