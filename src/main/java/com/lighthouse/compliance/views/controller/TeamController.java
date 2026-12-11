package com.lighthouse.compliance.views.controller;

import com.lighthouse.compliance.views.dto.TeamViews.PersonDetailRecord;
import com.lighthouse.compliance.views.dto.TeamViews.TeamData;
import com.lighthouse.compliance.views.service.TeamService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/team")
@PreAuthorize("hasRole('MANAGER')")
public class TeamController {

    private final TeamService team;

    @GetMapping
    TeamData team() {
        return team.team();
    }

    @GetMapping("/{personId}")
    PersonDetailRecord person(@PathVariable UUID personId) {
        return team.person(personId);
    }
}
