package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.CalculationRun;
import com.lighthouse.compliance.views.dto.TeamViews.PersonDetailRecord;
import com.lighthouse.compliance.views.dto.TeamViews.TeamData;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final RunLocator runs;
    private final CallerResolver callers;
    private final ViewCache cache;
    private final TeamQueries teamQueries;
    private final PersonDetailQueries detailQueries;
    private final OperationLog operations;

    public TeamData team() {
        Instant started = operations.start();
        CalculationRun run = runs.baselineRun();
        UUID managerId = callers.resolve().personId();
        TeamData team = cache.through("team", run.getId(), managerId.toString(), TeamData.class, () -> teamQueries.team(run, managerId));
        operations.success("team.view", run.getId(), team.rows().size(), started);
        return team;
    }

    public PersonDetailRecord person(UUID personId) {
        Instant started = operations.start();
        CalculationRun run = runs.baselineRun();
        PersonDetailRecord detail = detailQueries.detail(run, callers.resolve().personId(), personId);
        operations.success("team.person", run.getId(), detail.obligations().size(), started);
        return detail;
    }
}
