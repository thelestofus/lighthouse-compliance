package com.lighthouse.compliance.views.controller;

import com.lighthouse.compliance.views.dto.EmployeeViews.EmployeeHome;
import com.lighthouse.compliance.views.dto.EmployeeViews.EmployeeObligations;
import com.lighthouse.compliance.views.dto.EmployeeViews.PlatformActivity;
import com.lighthouse.compliance.views.service.EmployeeViewService;
import com.lighthouse.compliance.views.service.PlatformActivityService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/compliance/me")
@PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'TRAINING')")
public class MeController {

    private final EmployeeViewService employee;
    private final PlatformActivityService platformActivity;

    @GetMapping("/home")
    EmployeeHome home() {
        return employee.home();
    }

    @GetMapping("/obligations")
    EmployeeObligations obligations() {
        return employee.obligations();
    }

    @GetMapping("/platform-activity")
    List<PlatformActivity> platformActivity() {
        return platformActivity.ofCaller();
    }
}
