package com.lighthouse.compliance.imports.domain;

import java.util.List;
import java.util.Map;

record XlsxRow(int number, Map<Integer, String> cells, List<Integer> errorColumns) {
}
