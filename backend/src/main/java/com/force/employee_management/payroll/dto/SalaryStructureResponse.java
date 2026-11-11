package com.force.employee_management.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalaryStructureResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        String employeeName,
        String designation,
        String department,
        String salaryType,
        BigDecimal legacySalary,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        List<SalaryComponentResponse> components,
        BigDecimal grossEarnings,
        BigDecimal employeeDeductions,
        BigDecimal estimatedNetPay,
        BigDecimal employerContributions,
        boolean estimated
) {
}
