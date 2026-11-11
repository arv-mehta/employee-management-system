package com.force.employee_management.payroll.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PayrollRunLineResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        String employeeName,
        String designation,
        String department,
        AttendancePayrollSummary attendance,
        BigDecimal paidDays,
        BigDecimal lossOfPayDays,
        boolean reviewed,
        Map<String, BigDecimal> variableEarnings,
        Map<String, BigDecimal> manualDeductions,
        List<String> warnings,
        BigDecimal grossEarnings,
        BigDecimal totalDeductions,
        BigDecimal netPayable,
        BigDecimal employerContributions,
        PayslipResponse payslip
) {
}
