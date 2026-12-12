package com.lighthouse.compliance.acceptance.service;

import com.lighthouse.compliance.acceptance.domain.AcceptanceCases;
import com.lighthouse.compliance.acceptance.domain.AcceptanceResult;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.CaseView;
import com.lighthouse.compliance.acceptance.dto.AcceptanceViews.RunView;
import com.lighthouse.compliance.acceptance.entity.AcceptanceCaseResult;
import com.lighthouse.compliance.acceptance.entity.AcceptanceRun;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class AcceptanceViewMapper {

    RunView view(AcceptanceRun run, List<AcceptanceCaseResult> stored) {
        Map<String, AcceptanceCaseResult> byCase = stored.stream()
                .collect(Collectors.toMap(item -> item.getId().caseId(), Function.identity()));
        List<CaseView> cases = AcceptanceCases.IDS.stream().map(caseId -> caseView(caseId, byCase.get(caseId))).toList();
        return new RunView(run.getId(), run.getExecutedAt(), run.getEnvironment(), run.getRecordedBy(), cases);
    }

    private static CaseView caseView(String caseId, AcceptanceCaseResult stored) {
        if (stored == null) {
            return new CaseView(caseId, "", AcceptanceResult.NOT_EXECUTED, "", "");
        }
        return new CaseView(caseId, stored.getRole(), stored.getResult(), stored.getObserved(), stored.getEvidence());
    }
}
