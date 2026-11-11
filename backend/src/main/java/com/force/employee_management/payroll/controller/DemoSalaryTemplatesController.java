package com.force.employee_management.payroll.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@Profile("demo")
@RestController
@RequestMapping("/api/payroll/demo-templates")
public class DemoSalaryTemplatesController {

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping
    public Map<String, Map<String, BigDecimal>> getDemoTemplates() {
        return Map.of(
                "construction", Map.of(
                        "BASIC", new BigDecimal("18000.00"),
                        "HRA", new BigDecimal("7200.00"),
                        "SITE_ALLOWANCE", new BigDecimal("2500.00"),
                        "CONVEYANCE_ALLOWANCE", new BigDecimal("1000.00"),
                        "ATTENDANCE_INCENTIVE", new BigDecimal("800.00"),
                        "EMPLOYEE_PF", new BigDecimal("2160.00"),
                        "PROFESSIONAL_TAX", new BigDecimal("200.00"),
                        "EMPLOYER_PF", new BigDecimal("2160.00")
                ),
                "operations", Map.of(
                        "BASIC", new BigDecimal("26000.00"),
                        "HRA", new BigDecimal("10400.00"),
                        "SPECIAL_ALLOWANCE", new BigDecimal("6500.00"),
                        "CONVEYANCE_ALLOWANCE", new BigDecimal("1600.00"),
                        "PERFORMANCE_BONUS", new BigDecimal("2500.00"),
                        "EMPLOYEE_PF", new BigDecimal("3120.00"),
                        "PROFESSIONAL_TAX", new BigDecimal("200.00"),
                        "EMPLOYER_PF", new BigDecimal("3120.00")
                )
        );
    }
}
