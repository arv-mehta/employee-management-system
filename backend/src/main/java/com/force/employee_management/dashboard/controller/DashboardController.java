package com.force.employee_management.dashboard.controller;

import com.force.employee_management.dashboard.dto.DashboardResponse;
import com.force.employee_management.dashboard.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.force.employee_management.dashboard.dto.EmployeeDashboardResponse;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping
    public DashboardResponse getDashboard() {
        return dashboardService.getDashboard();
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me")
    public EmployeeDashboardResponse getEmployeeDashboard(
            Authentication authentication
    ) {

        return dashboardService.getEmployeeDashboard(
                authentication.getName()
        );
    }
}